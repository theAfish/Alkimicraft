// Check local JSON models and compatible multipart pieces for z-fighting.
// Opposite sides of a thin mesh and edge-only contacts are intentional.
import { readdirSync, readFileSync } from 'node:fs'
import { fileURLToPath } from 'node:url'
import { join } from 'node:path'

const root = fileURLToPath(new URL('../src/main/resources/assets/alkimicraft/', import.meta.url))
const json = path => JSON.parse(readFileSync(join(root, path), 'utf8'))
const files = folder => readdirSync(join(root, folder), {recursive: true})
  .filter(f => f.endsWith('.json')).map(f => f.replaceAll('\\', '/'))
const directions = { west: 0, east: 0, down: 1, up: 1, north: 2, south: 2 }
const eps = 1e-6
const dot = (a, b) => a[0]*b[0] + a[1]*b[1] + a[2]*b[2]
const sub = (a, b) => a.map((v, i) => v - b[i])

function rotate(point, axis, angle, origin = [8, 8, 8], rescale = false) {
  if (!angle) return point
  const r = angle * Math.PI / 180
  const i = (axis + 1) % 3, j = (axis + 2) % 3
  const s = rescale ? 1 / Math.cos(r) : 1
  const a = (point[i] - origin[i]) * s, b = (point[j] - origin[j]) * s
  const p = [...point]
  p[i] = origin[i] + a * Math.cos(r) - b * Math.sin(r)
  p[j] = origin[j] + b * Math.cos(r) + a * Math.sin(r)
  return p
}

const models = new Map(files('models').map(file => [file.slice(0, -5), json('models/' + file)]))
function quads({model, x = 0, y = 0}) {
  let data = models.get(model)
  while (data && !data.elements) data = models.get(data.parent?.replace('alkimicraft:', ''))
  return (data?.elements ?? []).flatMap(({from, to, rotation, faces}, index) => {
    const transform = p => {
      if (rotation) p = rotate(p, 'xyz'.indexOf(rotation.axis), rotation.angle, rotation.origin, rotation.rescale)
      return rotate(rotate(p, 0, -x), 1, -y)
    }
    return Object.keys(faces).map(dir => {
      const axis = directions[dir], a = (axis + 1) % 3, b = (axis + 2) % 3
      const sign = ['west', 'down', 'north'].includes(dir) ? -1 : 1
      const p = [...from]
      if (sign > 0) p[axis] = to[axis]
      const v = transform(p)
      const normal = sub(transform(p.with(axis, p[axis] + sign)), v)
      const vertices = [v, transform(p.with(a, to[a])), transform(p.with(b, to[b])),
        transform(p.with(a, to[a]).with(b, to[b]))]
      return { id: model + '[' + index + '].' + dir, normal, vertices }
    })
  })
}

// Separating axis test on the two orthogonal edges of each rectangle.
function overlaps(a, b) {
  if (dot(a.normal, b.normal) <= 0 || b.vertices.some(v => Math.abs(dot(sub(v, a.vertices[0]), a.normal)) > eps)) return false
  for (const {vertices: [p, v, w]} of [a, b]) {
    for (const axis of [sub(v, p), sub(w, p)]) {
      const u = a.vertices.map(q => dot(q, axis)), t = b.vertices.map(q => dot(q, axis))
      if (Math.min(Math.max(...u), Math.max(...t)) - Math.max(Math.min(...u), Math.min(...t)) <= eps) return false
    }
  }
  return true
}

const issues = new Set()
function compare(left, right = left) {
  for (let i = 0; i < left.length; i++) {
    for (let j = left === right ? i + 1 : 0; j < right.length; j++) {
      if (overlaps(left[i], right[j])) issues.add(left[i].id + ' overlaps ' + right[j].id)
    }
  }
}

for (const [model, data] of models) if (data.elements) compare(quads({model}))
for (const file of files('blockstates')) {
  const seen = []
  for (const {when = {}, apply} of json('blockstates/' + file).multipart ?? []) {
    const variants = [apply].flat().map(v => quads({...v, model: v.model.replace('alkimicraft:', '')}))
    for (const prev of seen) {
      if (Object.keys(when).some(key => prev.when[key] &&
        !when[key].split('|').some(option => prev.when[key].split('|').includes(option)))) continue
      for (const a of prev.variants) for (const b of variants) compare(a, b)
    }
    seen.push({when, variants})
  }
}
for (const issue of issues) console.error(issue)
console.log(models.size + ' local model definitions, ' + issues.size + ' coplanar face overlaps')
if (issues.size) process.exitCode = 1
