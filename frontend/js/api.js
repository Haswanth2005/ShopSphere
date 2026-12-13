export const $ = (q, base = document) => base.querySelector(q),
  $$ = (q, base = document) => [...base.querySelectorAll(q)];
export const state = {
  me: null,
  cart: [],
  wish: [],
  categories: [],
  brands: [],
  offers: [],
  coupon: sessionStorage.coupon || "",
  shipping: "STANDARD",
};
export const act = {},
  forms = {},
  pages = {};
export const esc = (x) =>
  String(x ?? "")
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#39;");
export const money = (x) =>
    "₹" +
    Number(x).toLocaleString("en-IN", {
      minimumFractionDigits: Number.isInteger(Number(x)) ? 0 : 2,
      maximumFractionDigits: 2,
    }),
  date = (x) =>
    new Date(x).toLocaleDateString("en-IN", {
      day: "numeric",
      month: "short",
      year: "numeric",
    }),
  pretty = (x) =>
    String(x)
      .toLowerCase()
      .replaceAll("_", " ")
      .replace(/\b\w/g, (c) => c.toUpperCase());
export const icon = (name, size = 20) =>
  `<i data-lucide="${name}" width="${size}" height="${size}" aria-hidden="true"></i>`;
export const icons = () =>
  window.lucide?.createIcons({ attrs: { "stroke-width": 1.85 } });
export const photo = (url, name = "", cls = "") =>
  `<img class="${cls}" src="${esc(url || "/assets/mark.svg")}" alt="${esc(name)}" loading="lazy">`;
document.addEventListener(
  "error",
  (e) => {
    if (e.target.tagName === "IMG" && !e.target.src.endsWith("mark.svg"))
      e.target.src = "/assets/mark.svg";
  },
  true,
);
export const btn = (action, label, id = "", cls = "btn", title = "") =>
  `<button type="button" class="${cls}" data-do="${action}" data-id="${esc(id)}" ${title ? 'title="' + esc(title) + '" aria-label="' + esc(title) + '"' : ""}>${label}</button>`;
export const field = (name, label, type = "text", v = "", attrs = "required") =>
  `<label>${label}<input type="${type}" name="${name}" value="${esc(v)}" ${attrs}></label>`;
export const select = (name, label, items, v = "", attrs = "") =>
  `<label>${label}<select name="${name}" ${attrs}>${items
    .map((a) => {
      let [k, t] = Array.isArray(a) ? a : [a, pretty(a)];
      return `<option value="${esc(k)}" ${k == v ? "selected" : ""}>${esc(t)}</option>`;
    })
    .join("")}</select></label>`;
export const empty = (msg, href = "#shop", label = "Continue shopping") =>
  `<div class="empty">${icon("package-open", 46)}<h3>${msg}</h3><a class="btn" href="${href}">${label}</a></div>`;
let timer, refreshing;
export function toast(msg) {
  clearTimeout(timer);
  $("#toast").textContent = msg;
  $("#toast").classList.add("show");
  timer = setTimeout(() => $("#toast").classList.remove("show"), 3400);
}
export async function api(path, method = "GET", data, retry = true) {
  const form = data instanceof FormData;
  let r = await fetch("/api/" + path, {
    method,
    headers: {
      "X-Shop": "1",
      ...(!form && data ? { "Content-Type": "application/json" } : {}),
    },
    body: form ? data : JSON.stringify(data),
  });
  if (
    r.status === 401 &&
    retry &&
    !path.startsWith("auth/") &&
    localStorage.signed
  ) {
    try {
      await (refreshing ??= api("auth/refresh", "POST").finally(
        () => (refreshing = null),
      ));
      return api(path, method, data, false);
    } catch {
      delete localStorage.signed;
      state.me = null;
    }
  }
  let body = await r.text(),
    value = body ? JSON.parse(body) : null;
  if (!r.ok)
    throw Object.assign(new Error(value?.error || "Please try again."), {
      status: r.status,
    });
  return value;
}
export function modal(title, html, drawer = false) {
  const d = $("dialog");
  d.className = drawer ? "drawer" : "";
  d.innerHTML = `<div class="between"><h2>${title}</h2>${btn("close", icon("x"), "", "round", "Close")}</div>${html}`;
  icons();
  if (d.querySelector(".menu") && innerWidth >= 768) {
    const trigger =
      title === "All categories"
        ? $("header [data-do=categories]")
        : $(".adminbar [data-do=account]") || $("header [data-do=account]");
    if (trigger) {
      const box = trigger.getBoundingClientRect();
      d.classList.add("dropdown");
      d.style.setProperty("--anchor-top", box.bottom + 12 + "px");
      d.style.setProperty(
        "--anchor-left",
        Math.min(
          innerWidth - 316,
          Math.max(12, box.left - (title === "All categories" ? 0 : 80)),
        ) + "px",
      );
    }
  }
  if (!d.open) d.showModal();
  d.scrollTop = 0;
}
act.close = () => $("dialog").close();
export function confirmAction(title, run) {
  modal(
    title,
    `<div class="row">${btn("yes", "Confirm")}${btn("close", "Go back", "", "btn alt")}</div>`,
  );
  act.yes = async () => {
    act.close();
    await run();
  };
}
export const go = (hash) => {
  if (location.hash === "#" + hash) return act.route();
  location.hash = hash;
};
export const requireLogin = (next) => {
  if (state.me) return true;
  state.after = next;
  act.login();
  return false;
};
export const logo =
  '<a class="logo" href="#home"><img src="/assets/mark.svg" alt="">ShopSphere</a>';
export const ids = (a) => a.map((x) => [x.id, x.name]);
export const title = (text, href) =>
  `<div class="between section-title"><h2>${text}</h2><a class="link" href="#${href}">View all ${icon("arrow-right", 17)}</a></div>`;
export const skeleton = '<div class="skeleton"></div>';
