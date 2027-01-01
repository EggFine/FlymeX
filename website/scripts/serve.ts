// Serves dist/client the way Cloudflare does, to look at the finished site: bun run preview
const root = new URL("../dist/client", import.meta.url).pathname
const server = Bun.serve({
  port: Number(process.env.PORT ?? 4173),
  async fetch(request) {
    const path = decodeURIComponent(new URL(request.url).pathname)
    const tries = path.endsWith("/") ? [`${path}index.html`, `${path.slice(0, -1)}.html`] : [path, `${path}.html`, `${path}/index.html`]
    for (const one of tries) {
      const file = Bun.file(root + one)
      if (!one.includes("..") && (await file.exists())) return new Response(file)
    }
    const missing = Bun.file(root + (path.startsWith("/en") ? "/en/404.html" : "/404.html"))
    return new Response(missing, { status: 404, headers: { "content-type": "text/html; charset=utf-8" } })
  },
})
console.log(`http://localhost:${server.port}`)
