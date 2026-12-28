/**
 * 逐个 .vue 文件做模板编译检查，用于启动前发现「标签不配对」这类只会在 Vite 里爆出的错误。
 * 用 pnpm 的 .pnpm 目录直接 require，避免根依赖未提升导致 MODULE_NOT_FOUND。
 *
 * 关键坑：从文件里「切出」模板再编译，会丢掉 SFC 解析器对根节点的特殊对待，
 * 导致正常文件也被误报「Element is missing end tag」。
 * 所以这里把整份 .vue 源码原样交给 Vue 的 SFC 解析器（node_modules 里的 @vue/compiler-sfc），
 * 只报告 parse 阶段真正出现的编译错误。
 */
import fs from 'node:fs'
import path from 'node:path'
import { createRequire } from 'node:module'

const require = createRequire(import.meta.url)

const pnpmDir = path.resolve('node_modules/.pnpm')

function pickCompilerSfc() {
  const dirs = fs
    .readdirSync(pnpmDir)
    .filter((n) => n.startsWith('@vue+compiler-sfc@'))
    .sort()
  const last = dirs.pop()
  if (!last) {
    return null
  }
  return path.join(pnpmDir, last, 'node_modules/@vue/compiler-sfc/dist/compiler-sfc.cjs.js')
}

const sfcPath = pickCompilerSfc()
if (!sfcPath || !fs.existsSync(sfcPath)) {
  console.error('找不到 @vue/compiler-sfc')
  process.exit(2)
}

const { parse } = require(sfcPath)

const targets = process.argv.slice(2)
let failed = 0
const failedFiles = []

for (const file of targets) {
  const source = fs.readFileSync(file, 'utf8')
  const errors = []
  try {
    const { errors: parseErrors } = parse(source, { filename: file })
    for (const e of parseErrors || []) {
      errors.push(`${e.message} @行${e.loc?.start?.line}:${e.loc?.start?.column}`)
    }
  } catch (e) {
    errors.push(`THROW ${e.message}`)
  }
  if (errors.length) {
    failed++
    failedFiles.push(file)
    console.log(`FAIL  ${path.relative(process.cwd(), file)}`)
    errors.forEach((e) => console.log(`        ${e}`))
  }
}

console.log(`\n检查 ${targets.length} 个文件，失败 ${failed} 个`)
if (failedFiles.length) {
  console.log('失败清单：')
  failedFiles.forEach((f) => console.log(`  ${f}`))
}
process.exit(failed > 0 ? 1 : 0)
