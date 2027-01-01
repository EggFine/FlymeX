import { Link } from "@tanstack/react-router"
import { buttonClass } from "@/flyme"
import { useSay } from "@/say"

export function NotFound() {
  const say = useSay()
  return (
    <div className="empty page">
      <h1>{say("没有这个页面", "There is no such page")}</h1>
      <p>{say("地址可能写错了，或者页面已经改名。", "The address may be mistyped, or the page has another name now.")}</p>
      <Link to="/" className={buttonClass("light")}>{say("回到首页", "Go to the home page")}</Link>
    </div>
  )
}
