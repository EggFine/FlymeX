import { createFileRoute } from "@tanstack/react-router"
import { NotFound } from "@/parts/not-found"

export const Route = createFileRoute("/$")({
  head: () => ({ meta: [{ title: "FlymeX" }, { name: "robots", content: "noindex" }] }),
  component: NotFound,
})
