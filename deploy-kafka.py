"""火情预警平台 - Kafka 中间件部署脚本

与 deploy.py 保持一致的风格：读取项目根目录 .deploy-config.json 中的服务器配置，
通过 SSH 把 Kafka 组件安装到服务器指定目录，并以 systemd 托管，支持开机自启。

用法：
    python deploy-kafka.py                          # 全流程：预检 + 上传 + 安装 + 启动 + 冒烟验证
    python deploy-kafka.py --advertised 192.168.1.10  # 指定对外通告地址
    python deploy-kafka.py --install-dir /data/kafka
    python deploy-kafka.py --skip-upload            # 包已在服务器上时跳过上传
    python deploy-kafka.py --status                 # 只看服务状态
    python deploy-kafka.py --uninstall              # 停止并移除 systemd 服务（保留数据）

说明：
    - 组件包默认取 component/kafka_2.13-4.1.2.tgz（Apache 官方发行包，SHA512 已校验）；
    - Kafka 4.x 为纯 KRaft 模式，不需要额外部署 ZooKeeper；
    - Broker 要求 Java 17 及以上（部署时自动校验）。
"""

import argparse
import hashlib
import json
import os
import posixpath
import re
import sys
import time

import paramiko

# Windows 控制台默认 GBK 码页，直接 print 中文/符号会抛 UnicodeEncodeError。
# 统一把标准输出切到 UTF-8，保证在任何码页下都能正常打印（配合 chcp 65001 效果最佳）。
for _stream in (sys.stdout, sys.stderr):
    if hasattr(_stream, "reconfigure"):
        _stream.reconfigure(encoding="utf-8", errors="replace")

PROJECT_ROOT = os.path.dirname(os.path.abspath(__file__))
CONFIG_FILE = os.path.join(PROJECT_ROOT, ".deploy-config.json")

DEFAULT_PACKAGE = os.path.join(PROJECT_ROOT, "component", "kafka_2.13-4.1.2.tgz")
DEFAULT_CHECKSUM = os.path.join(PROJECT_ROOT, "component", "kafka_2.13-4.1.2.tgz.sha512")
DEFAULT_INSTALL_DIR = "/data/kafka"
KAFKA_VERSION = "4.1.2"
SCALA_VERSION = "2.13"

# systemd 单元模板：以普通用户身份运行，避免 Kafka 进程拿到 root 权限
SYSTEMD_UNIT = """[Unit]
Description=Apache Kafka {version} (KRaft mode) - Fire Warning Platform
Documentation=https://kafka.apache.org/documentation/
After=network-online.target
Wants=network-online.target

[Service]
Type=simple
User={user}
Group={group}
WorkingDirectory={install_dir}
Environment="JAVA_HOME={java_home}"
Environment="PATH={java_home}/bin:/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin"
Environment="KAFKA_HEAP_OPTS=-Xms2G -Xmx4G"
Environment="LOG_DIR={install_dir}/logs"
ExecStart={install_dir}/bin/kafka-server-start.sh {install_dir}/config/server-single-node.properties
ExecStop={install_dir}/bin/kafka-server-stop.sh
Restart=on-failure
RestartSec=10
TimeoutStopSec=60
LimitNOFILE=100000
SuccessExitStatus=143

[Install]
WantedBy=multi-user.target
"""


# ─────────────────────────── 终端输出 ───────────────────────────
def print_header(text):
    print("\n" + "=" * 60)
    print("  " + text)
    print("=" * 60)


def print_step(text):
    print("\n>> " + text)


def print_ok(text):
    print("  [OK] " + text)


def print_warn(text):
    print("  [!] " + text)


def print_err(text):
    print("  [X] " + text)


def print_info(text):
    print("    " + text)


# ─────────────────────────── 配置与连接 ───────────────────────────
def load_config():
    if not os.path.exists(CONFIG_FILE):
        print_err("未找到部署配置: %s" % CONFIG_FILE)
        print_info("请先运行 python deploy.py 生成，或手动创建该文件")
        sys.exit(1)
    with open(CONFIG_FILE, "r", encoding="utf-8") as f:
        return json.load(f)


def connect(cfg):
    server = cfg["server"]
    client = paramiko.SSHClient()
    client.set_missing_host_key_policy(paramiko.AutoAddPolicy())
    kwargs = {
        "hostname": server["host"],
        "port": server.get("port", 22),
        "username": server["username"],
        "timeout": 20,
    }
    if server.get("auth_type") == "key" and server.get("key_file"):
        kwargs["key_filename"] = server["key_file"]
        kwargs["allow_agent"] = False
    else:
        kwargs["password"] = server.get("password", "")
    client.connect(**kwargs)
    return client


def run_cmd(client, command, timeout=180, sudo_pwd=None):
    """执行远程命令，返回 (exit_code, stdout, stderr)。sudo 场景自动喂密码。"""
    if sudo_pwd and command.startswith("sudo "):
        wrapped = "printf '%s\\n' '%s' | sudo -S -p '' %s" % (
            sudo_pwd, sudo_pwd, command[5:])
    else:
        wrapped = command
    stdin, stdout, stderr = client.exec_command(wrapped, timeout=timeout)
    out = stdout.read().decode("utf-8", "replace")
    err = stderr.read().decode("utf-8", "replace")
    rc = stdout.channel.recv_exit_status()
    return rc, out, err


def run_check(client, command, timeout=180):
    """执行命令，失败即抛出异常。"""
    rc, out, err = run_cmd(client, command, timeout)
    if rc != 0:
        raise RuntimeError("命令失败 (rc=%d): %s\n%s" % (rc, command, err.strip() or out.strip()))
    return out


def has_path(client, path):
    """判断远端路径是否存在，不抛异常。"""
    rc, _, _ = run_cmd(client, "test -e %s" % path, 30)
    return rc == 0


# ─────────────────────────── 预检 ───────────────────────────
def preflight(client, install_dir, sudo_pwd):
    print_step("服务器预检")
    os_release = run_check(client, "cat /etc/os-release | head -3")
    print_info("系统: " + " / ".join(
        line.split("=", 1)[1].strip('"') for line in os_release.splitlines() if "PRETTY_NAME" in line))

    arch = run_check(client, "uname -m").strip()
    print_info("架构: " + arch)

    java_ver = run_check(client, "java -version 2>&1 | head -1")
    print_info("Java: " + java_ver.strip())
    match = re.search(r'version\s+"(\d+)', java_ver)
    major = int(match.group(1)) if match else 0
    if major < 17:
        raise RuntimeError("服务器 Java 版本过低 (major=%d)，Kafka 4.x Broker 要求 Java 17+" % major)
    print_ok("Java 版本满足要求 (>= 17)")

    disk = run_check(client, "df -h %s | tail -1" % install_dir).strip()
    print_info("磁盘: " + disk)

    for port in (9092, 9093):
        busy = run_check(
            client,
            "(ss -ltn 2>/dev/null || netstat -ltn 2>/dev/null) | grep -c ':%d ' || true" % port)
        if busy.strip() not in ("0", ""):
            raise RuntimeError("端口 %d 已被占用，请先释放或用 --broker-port 更换" % port)
    print_ok("端口 9092 / 9093 空闲")

    run_check(client, "mkdir -p %s && test -w %s" % (install_dir, install_dir))
    print_ok("安装目录可写: %s" % install_dir)
    return java_ver.strip()


# ─────────────────────────── 上传 ───────────────────────────
def upload_package(client, package_path, remote_dir):
    if not os.path.exists(package_path):
        raise RuntimeError("组件包不存在: %s" % package_path)

    local_size = os.path.getsize(package_path)
    remote_path = posixpath.join(remote_dir, os.path.basename(package_path))

    # 若先前上传到了安装目录之外（如 /data/xxx.tgz），先归位到安装目录内
    legacy = posixpath.join(posixpath.dirname(remote_dir), os.path.basename(package_path))
    if legacy != remote_path and has_path(client, legacy):
        run_check(client, "mkdir -p %s && mv %s %s" % (remote_dir, legacy, remote_path))
        print_info("已将先前位于 %s 的组件包移入安装目录: %s" % (legacy, remote_path))

    # 远端已有同尺寸文件时跳过上传，支持中断后重跑
    if has_path(client, remote_path):
        rc, out, _ = run_cmd(client, "stat -c %%s %s" % remote_path, 30)
        if rc == 0 and out.strip().isdigit() and int(out.strip()) == local_size:
            print_step("远端已存在同尺寸组件包，跳过上传")
            print_ok("已存在: %s (%.1f MB)" % (remote_path, local_size / 1024 / 1024))
            return remote_path

    print_step("上传组件包 (%.1f MB)" % (local_size / 1024 / 1024))

    sftp = client.open_sftp()
    try:
        last_pct = -1
        start = time.time()

        def progress(done, _total):
            # paramiko 的 putfo 回调 total 不可靠，这里统一用本地文件大小计算进度
            nonlocal last_pct
            pct = int(done * 100 / local_size)
            if pct >= last_pct + 10:
                last_pct = pct - pct % 10
                speed = done / max(time.time() - start, 0.1) / 1024 / 1024
                sys.stdout.write("\r    上传中 %3d%%  (%.1f MB/s)" % (pct, speed))
                sys.stdout.flush()

        sftp.putfo(open(package_path, "rb"), remote_path, callback=progress, confirm=True)
        sys.stdout.write("\r    上传完成 100%%                    \n")
    finally:
        sftp.close()

    rc, out, _ = run_cmd(client, "stat -c %%s %s" % remote_path, 30)
    remote_size = int(out.strip()) if rc == 0 and out.strip().isdigit() else -1
    if remote_size != local_size:
        raise RuntimeError("上传后大小不一致: 远端 %d != 本地 %d" % (remote_size, local_size))
    print_ok("已上传: %s (%.1f MB)" % (remote_path, remote_size / 1024 / 1024))
    return remote_path


def parse_expected_sha512(sum_file):
    """解析 Apache 官方 .sha512（BSD 格式：首行 '文件名:'，其后为分行的哈希）。"""
    with open(sum_file, "r", encoding="utf-8") as f:
        raw = f.read()
    raw = re.sub(r"(?im)^\s*kafka[^\r\n]*:", "", raw)
    hex_str = re.sub(r"\s", "", raw).lower()
    if not re.fullmatch(r"[0-9a-f]{128}", hex_str):
        raise RuntimeError("无法解析校验文件: %s" % sum_file)
    return hex_str.upper()


def verify_checksum(client, remote_path):
    print_step("校验 SHA512")
    local_sum = DEFAULT_CHECKSUM
    if not os.path.exists(local_sum):
        print_warn("本地缺少校验文件，跳过校验")
        return

    expected = parse_expected_sha512(local_sum)

    # 先在本地核对一遍，避免把损坏的包传上去
    local_pkg = os.path.join(PROJECT_ROOT, "component", os.path.basename(remote_path))
    if os.path.exists(local_pkg):
        digest = hashlib.sha512()
        with open(local_pkg, "rb") as f:
            for chunk in iter(lambda: f.read(1024 * 1024), b""):
                digest.update(chunk)
        if digest.hexdigest().upper() != expected:
            raise RuntimeError("本地组件包 SHA512 与官方校验值不一致，文件可能损坏")
        print_ok("本地组件包 SHA512 与 Apache 官方值一致")

    # 上传 GNU 格式校验文件（GNU sha512sum -c 不识别 Apache 的 BSD 格式）
    sum_path = remote_path + ".sha512"
    sftp = client.open_sftp()
    try:
        with sftp.open(sum_path, "w") as fh:
            fh.write("%s  %s\n" % (expected.lower(), os.path.basename(remote_path)))
    finally:
        sftp.close()

    out = run_check(client, "cd %s && sha512sum -c %s 2>&1"
                    % (posixpath.dirname(remote_path), posixpath.basename(sum_path)), 600)
    if "OK" not in out:
        raise RuntimeError("服务器端 SHA512 校验失败: %s" % out.strip())
    print_ok("服务器端 SHA512 校验通过")


# ─────────────────────────── 安装 ───────────────────────────
def install(client, remote_path, install_dir):
    print_step("解压安装到 %s" % install_dir)
    run_check(client, "mkdir -p %s" % install_dir)
    # --strip-components=1: 让 install_dir 直接成为 Kafka 根目录
    run_check(client,
              "tar -xzf %s -C %s --strip-components=1 --no-same-owner" % (remote_path, install_dir),
              timeout=600)
    run_check(client, "chmod +x %s/bin/*.sh" % install_dir)
    run_check(client, "mkdir -p %s/logs %s/data/kraft-logs" % (install_dir, install_dir))
    print_ok("解压完成，Kafka 根目录: %s" % install_dir)
    upload_custom_scripts(client, install_dir)


def upload_custom_scripts(client, install_dir):
    """上传自研的启动/停止脚本（官方 tgz 不含这些文件）。"""
    local_bin = os.path.join(PROJECT_ROOT, "component",
                             "kafka_%s-%s" % (SCALA_VERSION, KAFKA_VERSION), "bin")
    scripts = ["kafka-kraft-start.sh", "kafka-kraft-stop.sh"]
    uploaded = []
    sftp = client.open_sftp()
    try:
        for name in scripts:
            local = os.path.join(local_bin, name)
            if not os.path.exists(local):
                print_warn("本地缺少脚本，跳过: %s" % name)
                continue
            remote = "%s/bin/%s" % (install_dir, name)
            sftp.put(local, remote)
            uploaded.append(name)
    finally:
        sftp.close()
    if uploaded:
        run_check(client, "chmod +x %s" % " ".join(
            "%s/bin/%s" % (install_dir, name) for name in uploaded))
        print_ok("已上传自研脚本: %s" % ", ".join(uploaded))


def write_config(client, install_dir, advertised_ip):
    print_step("生成 broker 配置")
    cfg_path = "%s/config/server-single-node.properties" % install_dir
    official = "%s/config/server.properties" % install_dir

    # 优先上传本地定制模板（带中文注释说明）；没有则基于官方 server.properties 生成
    local_tpl = os.path.join(PROJECT_ROOT, "component", "kafka_%s-%s" % (SCALA_VERSION, KAFKA_VERSION),
                             "config", "server-single-node.properties")
    if os.path.exists(local_tpl):
        sftp = client.open_sftp()
        try:
            sftp.put(local_tpl, cfg_path)
        finally:
            sftp.close()
        print_info("已上传本地配置模板: component/kafka_*/config/server-single-node.properties")
    elif has_path(client, official):
        run_check(client, "cp %s %s" % (official, cfg_path))
        print_info("基于官方 config/server.properties 生成配置")
    else:
        raise RuntimeError("找不到配置模板，且服务器上不存在 config/server.properties")

    run_check(client, "sed -i 's|^advertised.listeners=.*|advertised.listeners=PLAINTEXT://%s:9092,CONTROLLER://localhost:9093|' %s"
              % (advertised_ip, cfg_path))
    run_check(client, "sed -i 's|^log.dirs=.*|log.dirs=%s/data/kraft-logs|' %s" % (install_dir, cfg_path))
    content = run_check(client, "grep -E '^(advertised.listeners|log.dirs|process.roles|listeners)=' %s" % cfg_path)
    for line in content.strip().splitlines():
        print_info(line.strip())
    print_ok("配置已写入 %s" % cfg_path)


def format_storage(client, install_dir):
    print_step("初始化 KRaft 存储目录")
    meta = "%s/data/kraft-logs/meta.properties" % install_dir
    if has_path(client, meta):
        print_ok("存储目录已初始化，跳过")
        return
    cluster_id = run_check(client, "%s/bin/kafka-storage.sh random-uuid" % install_dir).strip().splitlines()[-1]
    print_info("cluster.id = %s" % cluster_id)
    # Kafka 4.x 单节点必须使用 --standalone（替代旧版 controller.quorum.voters 配置）
    run_check(client, "%s/bin/kafka-storage.sh format --standalone -t %s -c %s/config/server-single-node.properties"
              % (install_dir, cluster_id, install_dir), timeout=300)
    print_ok("存储目录初始化完成")


def install_systemd(client, install_dir, user, sudo_pwd):
    print_step("安装 systemd 服务")
    java_home = run_check(
        client, "dirname $(dirname $(readlink -f $(which java)))").strip()
    group = run_check(client, "id -gn %s" % user).strip()
    unit = SYSTEMD_UNIT.format(version=KAFKA_VERSION, user=user, group=group,
                               install_dir=install_dir, java_home=java_home)
    local_unit = os.path.join(PROJECT_ROOT, ".kafka.service.tmp")
    with open(local_unit, "w", encoding="utf-8") as f:
        f.write(unit)
    sftp = client.open_sftp()
    try:
        sftp.put(local_unit, "/tmp/kafka.service")
    finally:
        sftp.close()
    os.remove(local_unit)

    run_check(client, "sudo cp /tmp/kafka.service /etc/systemd/system/kafka.service", sudo_pwd=sudo_pwd)
    run_check(client, "sudo chown root:root /etc/systemd/system/kafka.service", sudo_pwd=sudo_pwd)
    run_check(client, "sudo systemctl daemon-reload", sudo_pwd=sudo_pwd)
    run_check(client, "sudo systemctl enable kafka", sudo_pwd=sudo_pwd)
    print_ok("systemd 单元已安装: /etc/systemd/system/kafka.service (User=%s, JAVA_HOME=%s)"
             % (user, java_home))


def start_service_user(client, install_dir):
    """以普通用户身份启动（不依赖 root，不写系统目录），进程托管在安装目录内。"""
    print_step("启动服务（普通用户，后台运行）")
    run_check(client, "%s/bin/kafka-kraft-start.sh -d" % install_dir, timeout=300)
    time.sleep(15)
    pid = ""
    if has_path(client, "%s/kafka.pid" % install_dir):
        pid = run_check(client, "cat %s/kafka.pid" % install_dir).strip()
    listening = run_check(
        client, "(ss -ltn 2>/dev/null | grep -c ':9092 ') || true").strip()
    if listening in ("0", ""):
        logs = run_check(client, "tail -30 %s/logs/kraft-server.log 2>/dev/null || true" % install_dir)
        raise RuntimeError("Kafka 未监听 9092 端口。日志尾部:\n%s" % logs.strip())
    print_ok("Kafka 已启动 (PID=%s, 监听 9092)" % (pid or "n/a"))
    print_info("日志: %s/logs/kraft-server.log" % install_dir)
    print_info("PID 文件: %s/kafka.pid" % install_dir)


def stop_service_user(client, install_dir):
    print_step("停止服务（普通用户）")
    run_check(client, "%s/bin/kafka-kraft-stop.sh || true" % install_dir, timeout=120)
    print_ok("已停止")


def smoke_test(client, install_dir):
    print_step("冒烟验证")
    out = run_check(client, "%s/bin/kafka-topics.sh --bootstrap-server localhost:9092 --list" % install_dir,
                    timeout=180)
    print_ok("broker 可连接，topic 列表: %s" % (out.strip() or "(空)"))

    topic = "_smoke_test_%d" % int(time.time())
    run_check(client, "%s/bin/kafka-topics.sh --bootstrap-server localhost:9092 --create "
                      "--topic %s --partitions 1 --replication-factor 1" % (install_dir, topic), timeout=180)
    print_ok("测试 topic 创建成功: %s" % topic)

    producer = "echo fire-warning-smoke | %s/bin/kafka-console-producer.sh " \
               "--bootstrap-server localhost:9092 --topic %s" % (install_dir, topic)
    run_check(client, producer, timeout=180)
    consumer = "%s/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic %s " \
               "--from-beginning --max-messages 1 --timeout-ms 20000" % (install_dir, topic)
    got = run_check(client, consumer, timeout=120)
    if "fire-warning-smoke" not in got:
        raise RuntimeError("消息消费失败，未读到测试消息:\n%s" % got.strip())
    print_ok("消息收发正常: fire-warning-smoke")

    run_check(client, "%s/bin/kafka-topics.sh --bootstrap-server localhost:9092 --delete --topic %s"
              % (install_dir, topic), timeout=180)
    print_ok("测试 topic 已清理")


def show_status(client, install_dir):
    print_step("服务状态")
    if has_path(client, "/etc/systemd/system/kafka.service"):
        print_info(run_check(client, "systemctl is-active kafka || true", 60).strip())
    pid = "n/a"
    if has_path(client, "%s/kafka.pid" % install_dir):
        pid = run_check(client, "cat %s/kafka.pid" % install_dir).strip()
    print_info("PID: %s" % pid)
    print_step("监听端口")
    print_info(run_check(client, "ss -ltnp 2>/dev/null | grep -E '9092|9093' || echo '(未监听)'", 60).strip())


def start_service_systemd(client, sudo_pwd):
    print_step("启动服务（systemd）")
    run_check(client, "sudo systemctl restart kafka", sudo_pwd=sudo_pwd, timeout=180)
    time.sleep(12)
    status = run_check(client, "systemctl is-active kafka", 60).strip()
    if status != "active":
        logs = run_check(client, "journalctl -u kafka -n 40 --no-pager", 60)
        raise RuntimeError("服务未进入 active 状态 (当前 %s)\n%s" % (status, logs))
    print_ok("kafka.service: active")


def detect_advertised_ip(client):
    """挑一个客户端可达的对外地址：优先物理网卡地址，跳过 docker/bridge 网卡。"""
    cmd = ("ip -4 -o addr show scope global | "
           "awk '$2 !~ /^(docker|br-|veth)/ {split($4, a, \"/\"); print a[1]}' | head -1")
    out = run_check(client, cmd, 60).strip()
    if not out:
        out = run_check(client, "hostname -I | awk '{print $1}'", 60).strip()
    return out.split()[0]


def uninstall(client, install_dir, sudo_pwd):
    print_step("停止并移除服务")
    run_check(client, "sudo systemctl stop kafka 2>/dev/null || true", sudo_pwd=sudo_pwd)
    run_check(client, "sudo systemctl disable kafka 2>/dev/null || true", sudo_pwd=sudo_pwd)
    run_check(client, "sudo rm -f /etc/systemd/system/kafka.service", sudo_pwd=sudo_pwd)
    run_check(client, "sudo systemctl daemon-reload", sudo_pwd=sudo_pwd)
    print_ok("服务已移除（数据目录 %s/data 保留）" % install_dir)


def main():
    parser = argparse.ArgumentParser(description="火情预警平台 Kafka 部署脚本")
    parser.add_argument("--install-dir", default=DEFAULT_INSTALL_DIR, help="Kafka 安装目录")
    parser.add_argument("--advertised", default=None, help="对外通告地址（默认自动探测网卡 IP）")
    parser.add_argument("--package", default=DEFAULT_PACKAGE, help="Kafka 安装包路径")
    parser.add_argument("--skip-upload", action="store_true", help="跳过上传（包已在服务器）")
    parser.add_argument("--with-systemd", action="store_true",
                        help="额外安装 systemd 服务（需 root 写 /etc/systemd/system）")
    parser.add_argument("--status", action="store_true", help="仅查看状态")
    parser.add_argument("--uninstall", action="store_true", help="停止并移除 systemd 服务")
    args = parser.parse_args()

    cfg = load_config()
    server = cfg["server"]
    sudo_pwd = server.get("password", "")

    print_header("Kafka %s 部署 -> %s@%s:%s" % (KAFKA_VERSION, server["username"],
                                               server["host"], server.get("port", 22)))
    client = connect(cfg)
    try:
        if args.status:
            show_status(client, args.install_dir)
            return

        if args.uninstall:
            uninstall(client, args.install_dir, sudo_pwd)
            return

        preflight(client, args.install_dir, sudo_pwd)

        advertised = args.advertised or detect_advertised_ip(client)
        print_ok("对外通告地址: %s" % advertised)

        # 组件包统一存放在安装目录内，避免在 /data 下散落文件
        remote_dir = posixpath.join(args.install_dir, "packages")
        run_check(client, "mkdir -p %s" % remote_dir)
        if args.skip_upload:
            remote_path = posixpath.join(remote_dir, os.path.basename(args.package))
            print_step("跳过上传，使用服务器已有包: %s" % remote_path)
        else:
            remote_path = upload_package(client, args.package, remote_dir)
        verify_checksum(client, remote_path)

        install(client, remote_path, args.install_dir)
        write_config(client, args.install_dir, advertised)
        format_storage(client, args.install_dir)

        if args.with_systemd:
            install_systemd(client, args.install_dir, server["username"], sudo_pwd)
            start_service_systemd(client, sudo_pwd)
        else:
            start_service_user(client, args.install_dir)

        smoke_test(client, args.install_dir)
        show_status(client, args.install_dir)

        print_header("部署完成")
        print_info("安装目录 : %s" % args.install_dir)
        print_info("连接地址 : %s:9092" % advertised)
        print_info("数据目录 : %s/data/kraft-logs" % args.install_dir)
        print_info("运行账号 : %s（普通用户）" % server["username"])
        print_info("启动命令 : %s/bin/kafka-kraft-start.sh -d" % args.install_dir)
        print_info("停止命令 : %s/bin/kafka-kraft-stop.sh" % args.install_dir)
        print_info("运维命令 : %s/bin/kafka-topics.sh --bootstrap-server %s:9092 --list"
                   % (args.install_dir, advertised))
    finally:
        client.close()


if __name__ == "__main__":
    try:
        main()
    except Exception as exc:  # noqa: BLE001
        print_err(str(exc))
        sys.exit(1)
