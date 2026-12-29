# -*- coding: utf-8 -*-
"""派生「系统原型」的界面模型：把功能清单翻译成可渲染的界面结构 + 示意数据

输入：tools/_prototype_data.json（build_prototype.py 解析产物）
输出：火情预警平台原型.html（数据以 __APPDATA__ 注入 template-app.html）
"""
import io
import json
import os
import re
import sys
from collections import OrderedDict

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8")

TOOLS = os.path.dirname(os.path.abspath(__file__))
OUT_DIR = os.path.abspath(os.path.join(TOOLS, ".."))
SRC = os.path.join(TOOLS, "_prototype_data.json")
TEMPLATE = os.path.join(TOOLS, "template-app.html")
OUT_HTML = os.path.join(OUT_DIR, "火情预警平台原型.html")

D = json.load(open(SRC, encoding="utf-8"))

# ---------------------------------------------------------------- 示意数据
REGION = ["东区", "南区", "西区", "北区", "中心区"]
PEOPLE = ["张伟", "李娜", "王强", "刘洋", "陈静", "赵磊", "孙鹏", "周敏"]
DEVICE_TYPE = ["枪机", "球机", "半球", "云台", "双光谱"]
CAM_IDS = ["65310002031320069548", "65322200801327018006", "65402604801327011134",
           "65320100021322002570", "65280105021322003035", "65310002031320043761"]
CHANNEL = ["通道-01", "通道-02", "通道-03", "通道-04", "通道-05", "通道-06"]
ONLINE = ["在线", "在线", "在线", "离线", "异常"]
ALARM_LEVEL = ["紧急", "重要", "一般"]
WORK_STATUS = ["待派单", "已派发", "处理中", "待复核", "已闭环"]
TASK_TYPE = ["取流抽帧", "复用取图"]
STRATEGY = ["森林防火一号策略", "重点区域加密策略", "园区常规策略", "夜间低频策略"]
GROUP = ["一号分组", "二号分组", "三号分组", "边界监控组"]
CHANNEL_TYPE = ["短信", "站内信", "对讲", "电话", "邮件"]
QUEUE_TOPIC = ["fire-video-stream", "fire-frame-image", "fire-alarm-event", "fire-work-order"]
CONSUMER_GROUP = ["fire-frame-extract-group", "fire-frame-ai-group", "fire-alarm-consumer",
                  "fire-work-order-group"]
NODE = ["node-01", "node-02", "node-03", "node-04", "node-05", "node-06"]
ALGO = ["烟火检测-YOLOv8", "烟雾识别-ConvNext", "火焰分割-UNet", "多光谱融合检测"]
PRIO = ["高", "中", "低"]
YESNO = ["是", "否"]

# 补全界面用到的列的示意值。取值全部按各字段在清单中的类型与取值范围给定。
FILLED_VALUES = {
    "设备编号":        lambda s: CAM_IDS[s % len(CAM_IDS)],
    "是否有火":        lambda s: YESNO[s % len(YESNO)],
    "疑似火点区域":    lambda s: "(%d, %d, %d, %d)" % (120 + s % 40, 96 + s % 30, 180 + s % 60, 140 + s % 50),
    "判定结果":        lambda s: ["非火情", "疑似火情", "确认火情"][s % 3],
    "判定依据":        lambda s: "命中告警规则 %d · 连续命中 %d 次" % (s % 3 + 1, s % 5 + 2),
    "超时类型":        lambda s: ["响应超时", "闭环超时"][s % 2],
    "升级级别":        lambda s: str(s % 3 + 1),
    "是否已通知上级":  lambda s: YESNO[s % len(YESNO)],
    "设备编号候选字段": lambda s: "deviceId, deviceCode, sn",
    "流地址候选字段":  lambda s: "flvUrl, rtmpUrl, rtspUrl",
    "流类型":          lambda s: ["rtsp", "rtmp", "flv", "mp4"][s % 4],
    "原始报文":        lambda s: '{"deviceId":"%s","flvUrl":"rtsp://10.20.%d.9/live/1"}' % (CAM_IDS[s % len(CAM_IDS)], 30 + s % 60),
    "失败原因":        lambda s: ["取流超时", "连接被重置", "图像校验不通过"][s % 3],
    "是否复用":        lambda s: YESNO[s % len(YESNO)],
    "消息体积":        lambda s: "%d KB" % (18 + s % 40),
    "开始 / 结束时间": lambda s: "2026-11-%02d %02d:%02d ~ %02d:%02d" % (10 + s % 8, 8 + s % 11, (s * 7) % 60, (s * 7 + 12) % 60, (s * 13) % 60),
}


def fake(col, seed):
    """按列名语义生成示意值（确定性）"""
    c = col or ""
    # 补全界面（清单标注「无独立页面」而由原型补出的界面）用到的列，单独取值
    if c in FILLED_VALUES:
        return FILLED_VALUES[c](seed)
    if "操作" in c:
        return "查看 编辑"
    if "跳转" in c:
        return "→"
    if any(k in c for k in ["编号", "告警号", "工单号", "任务号", "流水号"]):
        prefix = {"告警": "AL", "工单": "WO", "任务": "TK"}.get(c[:2], "ID")
        return "%s-2026%04d" % (prefix, 1000 + seed * 7 % 8999)
    if "设备" in c:
        return CAM_IDS[seed % len(CAM_IDS)]
    if "区域" in c or "所属区" in c:
        return REGION[seed % len(REGION)]
    if "分组" in c:
        return GROUP[seed % len(GROUP)]
    if "通道" in c:
        return CHANNEL[seed % len(CHANNEL)]
    if "在线状态" in c:
        return ONLINE[seed % len(ONLINE)]
    if "状态" in c:
        return WORK_STATUS[seed % len(WORK_STATUS)]
    if "等级" in c:
        return ALARM_LEVEL[seed % len(ALARM_LEVEL)]
    if "类型" in c:
        return DEVICE_TYPE[seed % len(DEVICE_TYPE)]
    if "策略" in c and "名称" in c:
        return "%s %d 号" % (STRATEGY[seed % len(STRATEGY)], seed + 1)
    if "策略" in c:
        return STRATEGY[seed % len(STRATEGY)]
    if "优先级" in c:
        return PRIO[seed % len(PRIO)]
    if "时段" in c:
        return "%02d:00-%02d:00" % (seed % 4 * 6, (seed % 4 * 6 + 6) % 24)
    if "时间" in c or "时刻" in c or "日期" in c:
        return "2026-11-%02d %02d:%02d" % (10 + seed % 8, 8 + seed % 11, (seed * 7) % 60)
    if "接收人" in c or "处置人" in c or "责任人" in c or "值班" in c:
        return PEOPLE[seed % len(PEOPLE)]
    if "渠道" in c:
        return CHANNEL_TYPE[seed % len(CHANNEL_TYPE)]
    if "主题" in c:
        return QUEUE_TOPIC[seed % len(QUEUE_TOPIC)]
    if "消费组" in c:
        return CONSUMER_GROUP[seed % len(CONSUMER_GROUP)]
    if "节点" in c:
        return NODE[seed % len(NODE)]
    if "算法" in c:
        return ALGO[seed % len(ALGO)]
    if "张数" in c or "抽帧张" in c:
        return str(seed % 5 + 1)
    if "宽度" in c:
        return ["1920", "2560", "1280"][seed % 3]
    if "高度" in c:
        return ["1080", "1440", "720"][seed % 3]
    if "质量" in c:
        return str([70, 75, 80, 85][seed % 4])
    if "速率" in c or "率" in c:
        return "%d.%d/s" % (12 + seed % 30, seed % 10)
    if "积压" in c or "数量" in c or "条数" in c or "次数" in c or "阈值" in c:
        return str(seed * 3 + 5)
    if "权重" in c or "配额" in c:
        return str(10 * (seed % 9 + 1))
    if "复用窗口" in c or "窗口" in c:
        return "%d 分钟" % (5 * (seed % 6 + 1))
    if "间隔" in c:
        return "%d 秒" % (5 * (seed % 12 + 1))
    if "时长" in c or "时限" in c:
        return "%d 分钟" % (10 * (seed % 6 + 1))
    if "尺寸" in c or "分辨率" in c:
        return ["1920×1080", "2560×1440", "1280×720"][seed % 3]
    if "耗时" in c:
        return "%d ms" % (800 + seed * 137 % 4200)
    if "结论" in c or "结果" in c:
        return ["识别为火情", "疑似火情", "非火情"][seed % 3]
    if "置信度" in c:
        return "%.2f" % (0.60 + (seed % 40) / 100.0)
    if "CPU" in c or "内存" in c or "磁盘" in c or "水位" in c:
        return "%d%%" % (25 + seed % 60)
    if "端口" in c:
        return str(9000 + seed % 90)
    if "地址" in c or "路径" in c:
        return "/data/fire_capture/%s" % ("frames" if "帧" in c or "图" in c else "logs")
    if "版本" in c:
        return "v%d.%d" % (1 + seed % 3, seed % 6)
    if "名称" in c:
        return "%s%s %d 号" % (REGION[seed % len(REGION)], c[:2], seed + 1)
    if "参数" in c or "摘要" in c or "内容" in c or "说明" in c:
        return "已按策略配置"
    if "数量" in c or "个数" in c:
        return str(seed + 1)
    return "%s %d" % (c, seed + 1)


# ---------------------------------------------------------------- 列 / 分组提取
def extract_columns(entry):
    """从「列表页（列：A / B / C）」中取出列名"""
    cols = []
    m = re.search(r"列[：:]\s*([^）)]+)", entry or "")
    if m:
        cols = [c.strip() for c in re.split(r"[/、,，]", m.group(1)) if c.strip()]
    return cols


def extract_groups(entry):
    """从「编辑表单（分组：X / Y / Z）」中取出分组名"""
    groups = []
    m = re.search(r"分组[：:]\s*([^）)]+)", entry or "")
    if m:
        groups = [g.strip() for g in re.split(r"[/、,，]", m.group(1)) if g.strip()]
    return groups


def enum_options(field):
    """从类型描述里取出枚举值"""
    m = re.search(r"\[([^\]]+)\]", field or "")
    if not m:
        return []
    return [x.strip() for x in re.split(r"[/、,，]", m.group(1)) if x.strip()]


def field_control(f):
    """字段 → 表单控件类型"""
    name, typ, dflt, desc = f
    opts = enum_options(typ) or enum_options(desc)
    t = (typ or "") + (desc or "")
    # 上传控件只认「确实要传文件」的字段名，避免把「图片宽度 / 图片格式」误判成上传
    if any(k in name for k in ["照片", "文件", "附件", "截图"]):
        return "upload"
    if "多行文本" in t:
        return "textarea"
    if "开关" in t or "布尔" in t:
        return "switch"
    if "整数" in t or "小数" in t or "数字" in t:
        return "number"
    if "时长" in t or "时间" in t or "日期" in t:
        return "datetime"
    if opts:
        return "select"
    if "只读" in t:
        return "readonly"
    return "text"


# ---------------------------------------------------------------- 实体关系与绑定落地
# 《功能清单》的「实体关系与绑定」表给出 25 条绑定关系，并逐条写明「在原型上的界面体现」。
# 这里按界面体现 / 建立方式文字里提到的页面，把关系挂到对应功能上；映射表显式维护，可逐条核对。
BIND_PAGE = [
    # —— 页面指向词 →《功能清单》现行二级功能名 ——
    # 清单 2026-11-19 精简后模块重划（35 个二级功能），此处按原文「界面体现 / 建立方式」
    # 里点名的页面重新对齐现行功能名；点不到页面的关系不再硬挂，避免臆造。
    ("设备详情", "设备列表"),
    ("设备档案", "设备列表"),
    ("分组详情", "设备分组"),
    ("策略编辑页", "抽帧策略配置"),
    ("策略列表", "抽帧策略配置"),
    ("抽帧策略编辑表单", "抽帧策略配置"),
    ("规则编辑页", "告警规则配置"),
    ("告警规则编辑表单", "告警规则配置"),
    ("路由规则页", "算法结果"),
    ("任务列表", "定时任务调度"),
    ("任务详情", "定时任务调度"),
    ("节点详情", "节点登记与启停"),
    ("节点订阅关系查看页", "节点订阅关系查看"),
    ("Topic 详情", "消费管道与重投配置"),
    ("消费管道详情", "消费管道与重投配置"),
    ("消费管道配置", "消费管道与重投配置"),
    ("管道编辑页", "消费管道与重投配置"),
    ("告警详情", "告警记录"),
    ("告警列表", "告警记录"),
    ("工单详情", "工单列表"),
    ("工单列表", "工单列表"),
    ("算法目录", "算法目录管理"),
    ("通知记录页", "通知记录"),
]

# 「界面体现」「建立方式」里没有点名页面、但按语义应当落地的功能，显式维护，便于逐条核对。
BIND_EXTRA = {
    "R-02": ["分组策略绑定"],              # 设备分组—抽帧策略：新清单「分组策略绑定」承载的正是这条绑定
    "R-10": ["节点性能采集"],               # 抽帧任务—服务器节点：节点详情页展示「正在处理的任务数」
    "R-13": ["消费管道与重投配置"],          # 消费管道—消费组：管道编辑页用消费组下拉
    "R-15": ["算法调用记录"],               # 算法调用—识别结论—告警：追溯链路可下钻到调用记录
    "R-18": ["工单列表"],                   # 工单—处置—复核：工单详情用时间轴串联
    "R-19": ["设备自动巡检"],           # 设备—设备类工单：掉线判定策略在设备自动巡检中配置
    "R-20": ["节点监控", "节点性能采集"],    # 服务器节点—节点类工单：节点侧策略与水位曲线
    "R-22": ["告警记录"],                   # 抽帧图片—复用来源图：复用帧标识出现在告警详情的时间轴上
    "R-26": ["告警规则配置"],               # 告警规则—设备分组：规则编辑表单顶部的分组多选
}


def build_bind_index(bindings):
    """返回 (功能 → 绑定关系列表, (功能, 字段) → 绑定关系)

    页面归属同时看两段原文：
      · 「界面体现」—— 原文写明该关系在哪个页面/详情页/编辑页上体现
      · 「建立方式」—— 原文写明在哪个页面做这个绑定（有时界面体现只描述控件形态，不点页面名）
    """
    by_page = {}
    by_field = {}
    for b in bindings:
        ui = b.get("ui") or ""
        how = b.get("how") or ""
        seen = set()
        for kw, page in BIND_PAGE:
            if page not in F_NAMES:
                continue
            if kw not in ui and kw not in how:
                continue
            if page in seen:
                continue
            seen.add(page)
            by_page.setdefault(page, []).append(
                OrderedDict(l2=page, no=b["no"], name=b["name"], form=b["form"],
                            chain=b["chain"], mid=b["mid"], card=b["card"], key=b["key"],
                            how=how, rule=b["rule"], impact=b["impact"],
                            status=b["status"], ui=ui))
        # 显式补挂：原文未点名页面但按语义应当落地的功能
        for page in BIND_EXTRA.get(b["no"], []):
            if page not in F_NAMES or page in seen:
                continue
            seen.add(page)
            by_page.setdefault(page, []).append(
                OrderedDict(l2=page, no=b["no"], name=b["name"], form=b["form"],
                            chain=b["chain"], mid=b["mid"], card=b["card"], key=b["key"],
                            how=how, rule=b["rule"], impact=b["impact"],
                            status=b["status"], ui=ui))
        # 「建立方式」里点名的字段 → 该字段加绑定提示。
        # 目标字段必须在清单里真实存在，否则改用 BIND_FIELD_OVERRIDE 指定落点。
        for m in re.finditer(r"在([^，。；、]+?)的「([^」]+)」", how):
            fn, fname = m.group(1).strip(), m.group(2).strip()
            target = fn if fn in F_NAMES else None
            if not target:
                for kw, page in BIND_PAGE:
                    if fn.startswith(kw[:3]):
                        target = page
                        break
            if not target:
                continue
            if fname not in F_FIELDS.get(target, ()):
                continue
            by_field.setdefault((target, fname), []).append(
                OrderedDict(no=b["no"], name=b["name"], chain=b["chain"], how=b["how"]))
        # 显式补挂：原文字段已改名或改挂位置
        for target, fname in BIND_FIELD_OVERRIDE.get(b["no"], []):
            if target not in F_NAMES or fname not in F_FIELDS.get(target, ()):
                continue
            by_field.setdefault((target, fname), []).append(
                OrderedDict(no=b["no"], name=b["name"], chain=b["chain"], how=b["how"]))
    return by_page, by_field


# 「建立方式」里点名的字段在新清单中已改名或改挂位置时，显式指定落点
BIND_FIELD_OVERRIDE = {
    # 原「抽帧策略配置·生效范围」在新清单中已不存在；设备分组与策略的绑定改由
    # 新增功能「分组策略绑定」的「绑定策略」字段承载
    "R-02": [("分组策略绑定", "绑定策略")],
    # 原文只写了「为管道指定消费组」，落到清单里的「绑定主题与消费组」字段
    "R-13": [("消费管道与重投配置", "绑定主题与消费组")],
    # 原文只写了「按触发事件、等级、区域设定接收人」，落到「通知范围」字段
    "R-25": [("通知规则配置", "通知范围")],
}

F_NAMES = set()
F_FIELDS = {}


# ---------------------------------------------------------------- 界面类型判定
# 《功能清单》V4.0 起新增「界面形态」列，二级功能明确写了它是列表页 / 表单页 / 详情页 /
# 弹窗 / 页面 / 无独立界面。原型以该列为准；只有「页面」这类泛化取值才回退到
# 「入口与页面要素」原文做关键词判定。
SHAPE_KIND = {
    "列表页": "list",
    "列表页 + 详情/表单": "list",
    "表单页": "form",
    "详情页": "detail",
    "弹窗": "popup",
    "无独立界面": "none",
    "页面": "",      # 泛化取值 → 回退关键词判定
}

# 清单标注「无独立界面」而由原型补出可操作界面的功能（新清单共 8 个二级功能）。
# 补全方式逐条记录在《功能清单》的「原型待确认」工作表（A01~A08）。
#   kind: form = 配置表单 / list = 查询列表
#   note: 页面上的参数来源说明，取自该功能「入口与页面要素」原文
NONE_UI = {
    "视频流接入":         ("form", "播放地址在设备档案中维护，此处为接入参数"),
    "消息解析与地址识别": ("list", "解析失败可在失败明细查询中查看"),
    "任务领取":           ("form", "领取速率在节点性能采集中观察，此处为领取参数"),
    "任务状态回传":       ("list", "任务状态进入抽帧运行观测，此处为执行状态明细"),
    "按流类型取流":       ("form", "参数在运行参数配置中调整，此处为按流类型的取流参数"),
    "单帧与多帧抽帧":     ("form", "抽帧张数与间隔由抽帧策略配置下发"),
    "画面编码与缩放":     ("form", "编码与缩放参数由抽帧策略配置下发"),
    "结果推送与失败处理": ("list", "推送结果在任务状态回传与失败明细查询中可见"),
}


def view_kind(entry, desc, l2="", shape=""):
    """界面类型判定。

    第一判据是《功能清单》新增的「界面形态」列；第二判据是「入口与页面要素」原文。
    但「底部标签」「左侧菜单树」「全屏展示」「矩阵表」这类**版面特征**比「界面形态」
    更具体（移动端 / 工作台 / 大屏 / 矩阵），因此优先于「界面形态」判定。
    「页面」是泛化取值，按原文关键词回退判定。
    """
    e = entry or ""
    s = (shape or "").strip()
    # 版面特征优先（比「界面形态」更具体）
    if "底部标签" in e:
        return "mobile"
    if "左侧菜单树" in e:
        return "console"
    if "全屏展示" in e or "大屏" in e:
        return "screen"
    if "矩阵表" in e:
        return "matrix"
    k = SHAPE_KIND.get(s)
    if k:
        # 「列表页」但入口写明顶部是指标卡片 / 统计卡片 + 趋势 → 看板式布局（工作台），
        # 这类页面的版面与普通列表不同，优先按看板渲染。
        if k == "list" and any(w in e for w in ["指标卡片", "统计卡片", "看板", "趋势图",
                                               "分三区", "分三个区", "观测页分"]):
            return "console"
        return k
    # shape 缺失或为「页面」→ 回退关键词判定
    if "无独立页面" in e:
        return "none"
    if "权限树" in e or "分组树" in e:
        return "tree"
    if any(w in e for w in ["统计页", "看板", "曲线", "趋势", "图表", "报表", "分布图"]):
        return "chart"
    if any(w in e for w in ["列表", "清单", "检索页", "查询页", "管理页"]):
        return "list"
    if any(w in e for w in ["表单", "配置", "编辑器", "操作页"]):
        return "form"
    if "详情" in e:
        return "detail"
    if "表格" in e:
        return "list"
    return "form"


def tabs_of(entry, kind, fields, cols, l2="", shape=""):
    """一个功能可能对应多个界面（列表 + 编辑表单 + 详情）→ 拆成 tab"""
    e = entry or ""
    groups = extract_groups(e)
    out = []

    # 分组 → (优先级, 命中关键词)。关键词写得更具体，避免「时间」「窗口」这类
    # 宽泛词把本属其它分组的字段抢走（如「复用时间窗口」应归「复用窗口」）。
    GROUP_SPEC = {
        # —— 抽帧策略配置 ——
        "基础参数":   (60, ["策略范围", "设备编码", "设备名称", "是否启用抽帧", "抽帧间隔", "抽帧张数", "会话上限"]),
        "生效时段":   (70, ["生效时段", "时段开始", "时段结束"]),
        "图片规格":   (90, ["图片宽", "图片高", "图片质量", "宽度", "高度", "质量", "尺寸", "分辨率"]),
        "识别算法":   (96, ["识别算法"]),
        "识别与告警": (92, ["置信度", "告警冷却", "复用", "识别", "告警"]),
        "拉流与重试": (90, ["拉流连接", "拉流读取", "拉流失败", "重试退避", "连续失败自动暂停", "流类型", "取流", "重试"]),
        # —— 告警规则配置 ——
        "判定条件":   (85, ["判定", "置信度", "阈值", "连续命中", "次数", "升级为"]),
        "算法结果映射": (94, ["算法结果映射", "结果映射"]),
        "分级条件":   (80, ["分级", "等级", "档", "映射"]),
        "去重条件":   (78, ["去重", "合并"]),
        "生效范围":   (75, ["生效范围", "生效对象", "适用对象", "设备分组", "分组", "触达方式", "通知范围", "区域", "范围"]),
        # —— 算法目录管理 ——
        "算法基础":   (70, ["算法名称", "适用场景", "版本"]),
        "接口与超时": (86, ["接口地址", "调用方式", "超时时间"]),
        "备份与熔断": (88, ["备份算法", "熔断触发条件", "熔断时长"]),
        "调用配额":   (84, ["QPS 上限", "QPS", "超限动作"]),
        # —— 通知规则配置 ——
        "通知方式":   (86, ["通知方式", "渠道降级", "通知渠道"]),
        "通知范围":   (85, ["通知范围", "范围"]),
        # —— 消费管道与重投配置 ——
        "管道基础":   (70, ["管道名称", "业务类型", "管道"]),
        "绑定关系":   (86, ["绑定", "消费组", "节点分组"]),
        # 组名以《功能清单》原文为准：清单 2026-11-19 17:55 版把「重投与死信」改名为「失败处理」，
        # 关键词按字段名匹配（提交时机 / 重试 / 超限），不改写清单原文的组名
        "失败处理":   (88, ["提交时机", "重试", "超限", "失败", "死信", "重投"]),
        "预警":       (75, ["积压", "预警"]),
    }

    def build_groups(gs):
        """把字段分配到各分组。

        分配规则：同一字段若被多个分组命中，取「命中关键词最长」的分组
        （更具体的词优先）；长度相同时取分组优先级更高的。
        未被任何分组命中的字段统一进「基础信息」兜底组。
        """
        buckets = {g: [] for g in gs}
        for f in fields:
            best_g, best_score = None, None
            for g in gs:
                spec = GROUP_SPEC.get(g)
                if not spec:
                    continue
                pri, keys = spec
                best_len = 0
                for k in keys:
                    if k in f[0] and len(k) > best_len:
                        best_len = len(k)
                if best_len == 0:
                    continue
                score = (best_len, pri)
                if best_score is None or score > best_score:
                    best_score, best_g = score, g
            if best_g is not None:
                buckets[best_g].append(f)

        res = []
        assigned = {id(x) for g in gs for x in buckets[g]}
        rest = [f for f in fields if id(f) not in assigned]
        if rest:
            res.append({"name": "基础信息", "fields": rest})
        for g in gs:
            if buckets[g]:
                res.append({"name": g, "fields": buckets[g]})
        return res

    if kind == "none":
        # 清单标注为「无独立界面」→ 按 NONE_UI 补全为可操作界面（记录见「原型待确认」A01~A08）
        sub, note = NONE_UI.get(l2, ("form", ""))
        if sub == "list":
            return [{"kind": "list", "label": "查询明细", "columns": cols or [],
                     "note": note, "filled": True}]
        return [{"kind": "form", "label": "配置表单",
                 "groups": [{"name": "参数配置", "fields": fields}],
                 "note": note, "filled": True}]

    # 原文里出现的附属界面。判定前先剥掉「」里引用的功能名 —— 那些是**别的页面**，
    # 不是本页的附属界面（如「告警详情页内的…；待确认告警在「告警列表与详情」中筛选处理」）。
    e2 = re.sub(r"「[^」]*」", "", e)
    # 列名被明确写出（「（列：…）」）说明该页确有一个列表面
    has_list = any(w in e2 for w in ["列表", "清单", "记录", "表格", "矩阵", "（列："])
    has_form = ("表单" in e2 or "配置" in e2 or "编辑器" in e2 or "勾选" in e2 or "模拟器" in e2
                or "弹窗" in e2 or "编辑" in e2)
    # 「详情页」「+ 详情」指本页有详情页；「在设备档案详情中展示…」指的是别的页面
    has_detail = ("详情页" in e2) or bool(re.search(r"[+＋]\s*详情", e2))
    has_chart = any(w in e2 for w in ["统计", "看板", "曲线", "趋势", "图表", "报表", "分布图", "监控"])
    has_tree = ("权限树" in e2 or "分组树" in e2)
    has_popup = "弹窗" in e2 or "弹层" in e2

    def form_tab(label="配置表单"):
        return {"kind": "form", "label": label,
                "groups": build_groups(groups) or
                          [{"name": "基础信息", "fields": fields}]}

    if kind == "screen":
        return [{"kind": "screen", "label": "指挥大屏"}]
    if kind == "mobile":
        return [{"kind": "mobile", "label": "移动端"}]
    if kind == "console":
        return [{"kind": "console", "label": "工作台", "fields": fields, "columns": cols or []}]

    if kind == "matrix":
        return [{"kind": "matrix", "label": "矩阵总览",
                 "columns": cols or extract_columns(e) or ["设备", "所属分组", "生效策略", "优先级"]}]
    if kind == "tree":
        return [{"kind": "tree", "label": "权限 / 分组树"}]

    # 弹窗形态：清单写明该功能以弹窗/弹层形式出现（设备在线直播、告警确认与上报等）
    if kind == "popup":
        if has_list:
            out.append({"kind": "list", "label": "列表", "columns": cols or []})
        out.append({"kind": "popup", "label": "弹窗面板", "groups": build_groups(groups) or
                    [{"name": "弹窗字段", "fields": fields}]})
        return out

    if kind == "chart":
        out.append({"kind": "chart", "label": "统计看板"})
        if has_list:
            out.append({"kind": "list", "label": "明细列表", "columns": cols or []})
        return out

    if kind == "detail":
        if has_list:
            out.append({"kind": "list", "label": "列表", "columns": cols or []})
        out.append({"kind": "detail", "label": "详情"})
        if has_chart:
            out.append({"kind": "chart", "label": "趋势"})
        return out

    if kind == "form":
        out.append(form_tab())
        if has_list:
            out.append({"kind": "list", "label": "列表", "columns": cols or []})
        if has_detail:
            out.append({"kind": "detail", "label": "详情"})
        return out

    # list
    out.append({"kind": "list", "label": "列表", "columns": cols or []})
    if has_form:
        out.append(form_tab("编辑表单"))
    if has_tree:
        out.append({"kind": "tree", "label": "权限 / 分组树"})
    if has_detail:
        out.append({"kind": "detail", "label": "详情"})
    if has_chart:
        out.append({"kind": "chart", "label": "统计"})
    if has_popup:
        out.append({"kind": "popup", "label": "弹窗面板",
                    "groups": [{"name": "弹窗字段", "fields": fields}]})
    return out


def build_rows(columns, seed_base, n=8):
    """生成示意行。种子步长取 7/11（与取值池长度 3~8 均不整除），避免同一列各行取值雷同"""
    rows = []
    for i in range(n):
        row = OrderedDict()
        for j, c in enumerate(columns):
            row[c] = fake(c, seed_base + i * 7 + j * 11)
        rows.append(row)
    return rows


# ---------------------------------------------------------------- 组装
F_NAMES.clear()
F_NAMES.update(f["l2"] for f in D["features"])
F_FIELDS.clear()
for f in D["features"]:
    F_FIELDS.setdefault(f["l2"], set()).update(x[0] for x in f["fields"])
BIND_BY_PAGE, BIND_FIELD = build_bind_index(D.get("bindings") or [])

APPS = []
for idx, f in enumerate(D["features"]):
    entry = f["entry"] or ""
    shape = f.get("shape") or ""
    kind = view_kind(entry, f["desc"], f["l2"], shape)
    fields = []
    for x in f["fields"]:
        base = [x[0], x[1], x[2], x[3], field_control([x[0], x[1], x[2], x[3]])]
        base.append(enum_options(x[1]) or enum_options(x[3]) or ["选项一", "选项二"]
                    if base[4] == "select" else [])
        # 实体关系：字段若在清单的绑定关系中被点名，附上绑定提示（与页面类型无关）
        tips = [b for b in BIND_FIELD.get((f["l2"], x[0]), [])]
        base.append([OrderedDict(no=t["no"], name=t["name"], chain=t["chain"]) for t in tips])
        fields.append(base)
    cols = extract_columns(entry)
    tabs = tabs_of(entry, kind, fields, cols, f["l2"], shape)
    for t in tabs:
        if t["kind"] == "list":
            if t.get("filled"):
                # 补全界面的列名直接取自「关键字段与取值」的字段名
                t["columns"] = t.get("columns") or [x[0] for x in fields][:8] or ["名称"]
            else:
                t["columns"] = t.get("columns") or cols or [x[0] for x in fields[:6]] or ["名称"]
            t["rows"] = build_rows(t["columns"], idx * 7 + 3)
        if t["kind"] == "matrix":
            t["columns"] = t.get("columns") or ["设备", "所属分组", "生效策略", "优先级"]
            t["rows"] = build_rows(t["columns"], idx * 5 + 1)
        if t["kind"] in ("form", "popup"):
            # 字段的枚举选项与绑定提示已在构造 fields 时统一附加，此处无需再处理
            t["groups"] = t.get("groups") or [{"name": "基础信息", "fields": fields}]
        if t["kind"] == "detail":
            t["fields"] = fields[:10]
            t["rows"] = build_rows([x[0] for x in fields[:8]] or ["名称"], idx * 3 + 2, 3)
    if kind == "none":
        # 补全界面：按 NONE_UI 把「无独立界面」的功能落成真实界面
        kind = tabs[0]["kind"]
        filled = True
    else:
        filled = False
    APPS.append(OrderedDict(
        no=idx + 1, dep=f["dep"], l1=f["l1"], l2=f["l2"], desc=f["desc"],
        status=f["status"], rules=f["rules"], flow=f["flow"], related=f["related"],
        entry=entry, shape=shape, kind=kind, tabs=tabs, nfields=len(fields), filled=filled,
        binds=BIND_BY_PAGE.get(f["l2"], []),
        # 《功能清单》新增的需求四列：目标描述 / 结果描述 / 需求描述 / 详细要求
        req=OrderedDict(
            goal=f.get("goal") or "", constraint=f.get("constraint") or "",
            acts=f.get("reqActs") or [], entry=f.get("reqEntry") or "",
            state=f.get("resState") or "", data=f.get("resData") or "",
            down=f.get("resDown") or "",
            fieldN=(f.get("detail") or {}).get("fieldN", 0),
            ruleN=(f.get("detail") or {}).get("ruleN", 0),
            rules=(f.get("detail") or {}).get("ruleLines") or [],
            flow=(f.get("detail") or {}).get("flow") or "",
        ),
    ))

# 菜单三层：服务归属 → 一级模块 → 二级功能（与项目侧栏层级一致）
MENU = []
for surf in D["depOrder"]:
    groups = []
    for g in D["l1Order"]:
        if g["dep"] != surf:
            continue
        items = [a for a in APPS if a["l1"] == g["l1"]]
        if not items:
            continue
        groups.append(OrderedDict(l1=g["l1"], pos=g["pos"], items=items))
    if groups:
        MENU.append(OrderedDict(dep=surf, n=sum(len(g["items"]) for g in groups), groups=groups))

payload = OrderedDict(
    meta=D["meta"], menu=MENU, apps=APPS,
    totals=D["totals"], flows=D["flows"], rules=D["rules"], supports=D["supports"],
    stStat=D["stStat"], depOrder=D["depOrder"], stOrder=D["stOrder"],
    # 实体关系控件化用的示意数据，与本文件顶部的示意数据保持同一来源
    demo=OrderedDict(
        group=GROUP, topic=QUEUE_TOPIC, consumer=CONSUMER_GROUP, node=NODE,
        algo=ALGO, region=REGION, dtype=DEVICE_TYPE, channel=CHANNEL,
        strategy=STRATEGY, person=PEOPLE, cam=CAM_IDS,
        level=ALARM_LEVEL, chType=CHANNEL_TYPE,
    ),
)

html = open(TEMPLATE, encoding="utf-8").read()
blob = json.dumps(payload, ensure_ascii=False, separators=(",", ":")).replace("</", "<\\/")
html = html.replace("__APPDATA__", blob)
with open(OUT_HTML, "w", encoding="utf-8", newline="\n") as f:
    f.write(html)

kinds = {}
for a in APPS:
    kinds[a["kind"]] = kinds.get(a["kind"], 0) + 1
print("界面数:", len(APPS), "| 菜单一级项:", len(MENU))
print("界面类型分布:", kinds)
print("输出:", OUT_HTML, os.path.getsize(OUT_HTML), "字节")
