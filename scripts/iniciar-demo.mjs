import { spawnSync } from 'node:child_process'
import { mkdir, readFile, writeFile } from 'node:fs/promises'
import { fileURLToPath } from 'node:url'
import { setTimeout as delay } from 'node:timers/promises'

const root = fileURLToPath(new URL('../', import.meta.url))
const output = new URL('../test-results/tercer-corte/', import.meta.url)
const identity = 'http://localhost:18081'
const frontend = 'http://localhost:13000'
const health = 'http://localhost:18080/actuator/health'

function docker(args) {
  const result = spawnSync('docker', args, {
    cwd: root,
    env: { ...process.env, KEYCLOAK_PUBLIC_URL: identity },
    stdio: 'inherit',
  })
  if (result.error || result.status !== 0) {
    throw new Error('Docker no pudo completar el arranque. Revisa la salida anterior y verifica que Docker Desktop esté abierto.')
  }
}

async function isReady() {
  try {
    const [web, api, login] = await Promise.all([
      fetch(frontend, { signal: AbortSignal.timeout(3000) }),
      fetch(health, { signal: AbortSignal.timeout(3000) }),
      fetch(identity + '/realms/piedrazul/.well-known/openid-configuration', { signal: AbortSignal.timeout(3000) }),
    ])
    return web.ok && api.ok && login.ok && (await api.json()).status === 'UP'
  } catch {
    return false
  }
}

async function start() {
  if (!(await isReady())) {
    const realmSource = new URL('../keycloak/piedrazul-realm.json', import.meta.url)
    const realm = (await readFile(realmSource, 'utf8')).replaceAll('http://localhost:3000', frontend)
    await mkdir(output, { recursive: true })
    await writeFile(new URL('realm-local.json', output), realm)
    docker(['compose', '-p', 'pztercercorte', '-f', 'docker-compose.yml', '-f', 'compose.demo.yml', 'up', '-d', '--build'])

    console.log('Esperando a PostgreSQL, la API y Keycloak...')
    const deadline = Date.now() + 240000
    while (!(await isReady())) {
      if (Date.now() >= deadline) throw new Error('Los servicios no quedaron disponibles a tiempo. Consulta los logs de Docker Compose.')
      await delay(3000)
    }
  }

  await import('./sembrar-demo.mjs')
  console.log('Aplicación: ' + frontend + '/')
  console.log('Credenciales: ' + fileURLToPath(new URL('credenciales-demo-local.txt', output)))
}

try {
  await start()
} catch (error) {
  console.error(error.message)
  process.exitCode = 1
}
