// 防抖函数
// 从原 @/utils/index.js 中提取，逻辑不变

/**
 * 防抖函数
 * @param func 要防抖的函数
 * @param wait 等待时间（毫秒）
 * @param immediate 是否立即执行
 */
export function debounce<T extends (...args: any[]) => any>(func: T, wait: number, immediate?: boolean): (...args: Parameters<T>) => ReturnType<T> | undefined {
  let timeout: ReturnType<typeof setTimeout> | null
  let args: Parameters<T> | null
  let context: any
  let timestamp: number
  let result: ReturnType<T> | undefined

  const later = function () {
    const last = +new Date() - timestamp
    if (last < wait && last > 0) {
      timeout = setTimeout(later, wait - last)
    } else {
      timeout = null
      if (!immediate) {
        result = func.apply(context, args!)
        if (!timeout) context = args = null
      }
    }
  }

  return function (this: any, ...args2: Parameters<T>): ReturnType<T> | undefined {
    context = this
    args = args2
    timestamp = +new Date()
    const callNow = immediate && !timeout
    if (!timeout) timeout = setTimeout(later, wait)
    if (callNow) {
      result = func.apply(context, args)
      context = args = null
    }
    return result
  }
}
