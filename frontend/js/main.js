import {
  $,
  state as s,
  act,
  forms,
  pages,
  api,
  icons,
  esc,
  toast,
  skeleton,
  empty,
} from "./api.js";
import { shell } from "../components/shell.js";
import { sync } from "./cart.js";
import "./auth.js";
import "./wishlist.js";
import "./checkout.js";
import "../pages/home.js";
import "./admin.js";
let sequence = 0;
function fail(e) {
  let d = $("dialog");
  if (d.open) {
    let p = $(".error-note", d) || document.createElement("p");
    p.className = "error-note error";
    p.textContent = e.message;
    d.prepend(p);
    d.scrollTop = 0;
  } else toast(e.message);
}
act.route = async () => {
  const run = ++sequence;
  let [key, id] = location.hash.slice(1).split("?")[0].split("/");
  key = key || "home";
  if (key !== "checkout") {
    s.checkout = null;
    s.shipping = "STANDARD";
  }
  if (key === "main") {
    $("main").focus();
    return;
  }
  act.close();
  document.body.classList.toggle("admin", key === "admin" && !!s.me?.admin);
  let main = $("main");
  main.innerHTML = skeleton;
  try {
    let html = await (Object.hasOwn(pages, key) ? pages[key] : pages.home)(id);
    if (run !== sequence) return;
    main.innerHTML = html;
    icons();
    window.scrollTo(0, 0);
    if (key === "admin") act.charts?.();
  } catch (e) {
    if (run === sequence) main.innerHTML = empty(esc(e.message));
    icons();
  }
};
async function handle(el, fn) {
  if (el?.disabled) return;
  if (el) el.disabled = true;
  try {
    await fn();
  } catch (e) {
    fail(e);
  } finally {
    if (el) el.disabled = false;
  }
}
document.addEventListener("click", (e) => {
  if (e.target === $("dialog")) {
    let rect = e.target.getBoundingClientRect();
    if (
      e.clientX < rect.left ||
      e.clientX > rect.right ||
      e.clientY < rect.top ||
      e.clientY > rect.bottom
    )
      act.close();
  }
  let button = e.target.closest("[data-do]"),
    a = e.target.closest("a");
  if (button)
    handle(button, () => act[button.dataset.do](button.dataset.id, button));
  if (a && a.hash) {
    act.close();
    if (a.hash === location.hash) {
      e.preventDefault();
      act.route();
    }
  }
  if (e.target.matches(".zoom img")) e.target.classList.toggle("enlarged");
});
document.addEventListener("submit", (e) => {
  e.preventDefault();
  let f = e.target,
    b = Object.fromEntries(new FormData(f));
  handle(e.submitter, async () => {
    if ("confirm" in b) {
      if (b.password !== b.confirm) throw Error("Passwords do not match.");
      delete b.confirm;
    }
    await forms[f.id](b, f, e.submitter);
  });
});
window.addEventListener("hashchange", act.route);
export async function metadata() {
  [s.categories, s.brands, s.offers] = await Promise.all(
    ["categories", "brands", "offers"].map((x) => api(x)),
  );
}
async function init() {
  try {
    await metadata();
    if (localStorage.signed) s.me = await api("me").catch(() => null);
    await sync();
    shell();
    await act.route();
  } catch (e) {
    $("main").innerHTML = empty(esc(e.message));
    icons();
  }
}
init();
import "./assistant.js";
