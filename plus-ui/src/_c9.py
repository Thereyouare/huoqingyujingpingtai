import io
p = r"api\business\algorithmgateway\callLog\callLogApi.ts"
t = io.open(p, encoding="utf-8").read()
block = """/**
 * 按保留期清理调用记录（物理删除，保留天数由参数配置）
 * @param keepDays 保留天数
 * @returns {Result<number>} 清理条数
 */
export const cleanCallLogs = (keepDays?: number): Result<number> => {
  return http.del<number>('/fire/aiCallLog/cleanAiCallLogs', { keepDays })
}

"""
assert block in t
t = t.replace(block, "")
io.open(p, "w", encoding="utf-8", newline="\n").write(t)
print("W callLogApi", len(t))
p = r"api\business\algorithmgateway\callLog\callLogTypes.ts"
t = io.open(p, encoding="utf-8").read()
old = " * 说明：调用记录由系统写入，页面只读（不提供新增、修改），只允许按保留期清理。"
assert old in t
t = t.replace(old, " * 说明：调用记录由系统写入，页面只读（不提供新增、修改、删除）。")
io.open(p, "w", encoding="utf-8", newline="\n").write(t)
print("W callLogTypes", len(t))
