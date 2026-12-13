import {
  $,
  $$,
  state as s,
  act,
  forms,
  pages,
  api,
  modal,
  go,
  esc,
  icon,
  btn,
  photo,
  logo,
  field,
  select,
  confirmAction,
  money,
  pretty,
  date,
  ids,
  toast,
  requireLogin,
} from "./api.js";
import { statuses, order } from "./checkout.js";
import { shell } from "../components/shell.js";
import { metadata } from "./main.js";
const sections = {
  dashboard: "layout-dashboard",
  products: "package",
  categories: "layout-grid",
  brands: "tag",
  orders: "shopping-bag",
  customers: "users",
  inventory: "boxes",
  coupons: "ticket-percent",
};
const graphs = {
  monthly: ["Monthly revenue", "line"],
  daily: ["Daily orders", "bar"],
  categories: ["Category sales", "doughnut"],
  top: ["Top selling products", "bar"],
  registration: ["Customer registrations", "line"],
  distribution: ["Order status", "doughnut"],
};
let section,
  params,
  rows,
  report,
  instances = [],
  collapsed = false;
async function dashboard() {
  report = await api("admin/dashboard?" + params);
  return `<form id="range" class="row">${field("from", "From", "date", params.get("from") || "", "")}${field("to", "To", "date", params.get("to") || "", "")}<button class="btn">Apply</button></form><div class="metrics">${Object.entries(
    {
      revenue: "Delivered revenue",
      orders: "Orders",
      customers: "All customers",
      products: "Active products",
      pending: "Pending orders",
      low: "Low stock",
      cancelled: "Cancelled",
      average: "Avg. delivered order",
    },
  )
    .map(
      ([k, t]) =>
        `<div class="panel"><small>${t}</small><h2>${["average", "revenue"].includes(k) ? money(report[k]) : report[k]}</h2></div>`,
    )
    .join("")}</div><div class="split account">${Object.entries(graphs)
    .map(
      ([k, [title]]) =>
        `<div class="panel"><h3>${title}</h3><div class="chart">${report[k].length ? '<canvas id="' + k + '"></canvas>' : "<p>No activity for this period.</p>"}</div></div>`,
    )
    .join("")}</div>`;
}
act.charts = async () => {
  instances.forEach((c) => c.destroy());
  instances = [];
  if (section !== "dashboard" || !report || !s.me?.admin) return;
  if (!window.Chart)
    await new Promise((resolve, reject) => {
      let script = document.createElement("script");
      script.src = "/assets/chart.umd.js";
      script.onload = resolve;
      script.onerror = reject;
      document.head.append(script);
    });
  for (let [k, [, type]] of Object.entries(graphs)) {
    if (!$("#" + k)) continue;
    let colors = [
      "#4f46e5",
      "#10b981",
      "#f59e0b",
      "#e879f9",
      "#0ea5e9",
      "#ef4444",
      "#818cf8",
      "#115e59",
      "#92400e",
      "#fb7185",
    ];
    instances.push(
      new Chart($("#" + k), {
        type,
        data: {
          labels: report[k].map((x) => x.label),
          datasets: [
            {
              data: report[k].map((x) => Number(x.amount)),
              backgroundColor: type === "doughnut" ? colors : colors[0],
              borderColor: type === "line" ? colors[0] : "white",
              borderRadius: 5,
              tension: 0.3,
            },
          ],
        },
        options: {
          responsive: true,
          maintainAspectRatio: false,
          plugins: {
            legend: { display: type === "doughnut", position: "right" },
          },
        },
      }),
    );
  }
};
const table = (head, body) =>
  `<div class="table"><table><thead><tr>${head.map((x) => "<th>" + x + "</th>").join("")}</tr></thead><tbody>${body.map((row) => "<tr>" + row.map((x) => "<td>" + x + "</td>").join("") + "</tr>").join("")}</tbody></table>${body.length ? "" : "<p>No matching records</p>"}</div>`;
async function manage() {
  if (section === "orders" && params.get("id"))
    return order(await api("admin/orders/" + Number(params.get("id"))), true);
  let data = await api(
    (["brands", "categories"].includes(section) ? "" : "admin/") +
      section +
      "?" +
      params,
  );
  rows = data.items || data;
  if (["brands", "categories", "coupons"].includes(section))
    rows = rows.filter((x) =>
      (x.name || x.code)
        .toLowerCase()
        .includes((params.get("q") || "").toLowerCase()),
    );
  const heads = {
    products: ["Product", "Brand", "Price", "Stock", "Active"],
    categories: ["Name", "Parent", "Description"],
    brands: ["Name"],
    orders: ["Order", "Customer", "Date", "Status", "Total"],
    customers: ["Customer", "Email", "Orders", "Spent", "Active"],
    inventory: ["Item", "Stock", "Availability"],
    coupons: ["Code", "Discount", "Expires", "Used", "Active"],
  };
  let html = table(
    [...heads[section], "Actions"],
    rows.map((r) => {
      let active = r.active ? "Yes" : "No",
        name = esc(r.name),
        edit = btn("edit", "Edit", r.id, "link"),
        remove = btn(
          "removeAdmin",
          section === "products" ? "Archive" : "Delete",
          r.id,
          "plain",
        );
      switch (section) {
        case "products":
          return [
            photo(r.image) + name,
            esc(r.brand),
            money(r.price),
            r.stock,
            active,
            edit + " " + remove,
          ];
        case "categories":
          return [
            name,
            esc(s.categories.find((c) => c.id === r.parent_id)?.name || "—"),
            esc(r.description),
            edit + " " + remove,
          ];
        case "brands":
          return [name, edit + " " + remove];
        case "orders":
          return [
            "#" + r.id,
            name,
            date(r.created_at),
            pretty(r.status),
            money(r.total),
            `<a class="link" href="#admin/orders?id=${r.id}">Manage</a>`,
          ];
        case "customers":
          return [
            name,
            esc(r.email),
            r.orders,
            money(r.spent),
            active,
            `<a class="link" href="#admin/orders?customer=${r.id}">History</a> ` +
              btn(
                "toggleCustomer",
                r.active ? "Disable" : "Enable",
                r.id,
                "plain",
              ),
          ];
        case "inventory":
          return [
            name,
            r.quantity,
            r.quantity === 0
              ? "Sold out"
              : r.quantity <= 5
                ? "Low stock"
                : "Available",
            btn("adjust", "Adjust", r.id, "link") +
              " " +
              btn("history", "History", r.id, "plain"),
          ];
        case "coupons":
          return [
            esc(r.code),
            r.kind === "FIXED" ? money(r.amount) : r.amount + "%",
            esc(r.expires),
            r.used + "/" + r.max_uses,
            active,
            edit,
          ];
      }
    }),
  );
  if (data.total > data.size)
    html += `<div class="pages">${[data.page - 1, data.page + 1]
      .filter((x) => x > 0 && x <= Math.ceil(data.total / data.size))
      .map((x) =>
        btn("adminPage", x < data.page ? "Previous" : "Next", x, "btn alt"),
      )
      .join("")}</div>`;
  return html;
}
const adminURL = (b) =>
  go(
    "admin/" +
      section +
      "?" +
      new URLSearchParams(Object.entries(b).filter(([, v]) => v)),
  );
act.adminPage = (page) => adminURL({ ...Object.fromEntries(params), page });
forms.range = adminURL;
forms.adminSearch = (b) => {
  if (section === "dashboard") section = "products";
  adminURL(b);
};
pages.admin = async (sub) => {
  if (!requireLogin(() => act.route())) return "";
  if (!s.me.admin) return "<h1>Administrator access required</h1>";
  section = Object.hasOwn(sections, sub) ? sub : "dashboard";
  params = new URLSearchParams(location.hash.split("?")[1]);
  let content = section === "dashboard" ? await dashboard() : await manage();
  return `<div class="workspace ${collapsed ? "collapsed" : ""}"><aside>${logo}${Object.entries(
    sections,
  )
    .map(
      ([k, i]) =>
        `<a title="${pretty(k)}" class="${section === k ? "current" : ""}" href="#admin/${k}">${icon(i)}<span>${pretty(k)}</span></a>`,
    )
    .join(
      "",
    )}<a href="#home">${icon("store")}<span>Storefront</span></a></aside>
<div class="work"><div class="between adminbar">${btn("collapse", icon("menu"), "", "round", "Toggle navigation")}<form id="adminSearch" class="row"><input type="search" placeholder="Search ${section === "dashboard" ? "products" : section}" name="q" aria-label="Search dashboard" value="${esc(params.get("q"))}">${section === "orders" ? select("status", "", [["", "All statuses"], ...statuses], params.get("status")) : section === "products" ? select("category", "", [["", "All categories"], ...ids(s.categories)], params.get("category")) : ""}<button class="round" aria-label="Search">${icon("search")}</button></form><div class="row">${btn("alerts", icon("bell"), "", "round", "Notifications")}${btn("account", icon("user"), "", "round", "Admin profile")}</div></div>
<div class="between"><h1>${pretty(section)}</h1>${["products", "categories", "brands", "coupons"].includes(section) ? btn("edit", icon("plus", 17) + " Add new") : ""}</div>${content}</div></div>`;
};
act.collapse = () => {
  collapsed = !collapsed;
  $(".workspace").classList.toggle("collapsed", collapsed);
};
act.alerts = async () => {
  let notes = await api("notifications");
  modal(
    "Notifications",
    notes.map((x) => "<p>" + esc(x.message) + "</p>").join("") ||
      "<p>No alerts yet</p>",
  );
  await api("notifications", "PUT");
};
forms.status = async (b, f) => {
  let save = async () => {
    await api("admin/orders/" + f.dataset.id + "/status", "PUT", b);
    await act.route();
  };
  if (b.status === "CANCELLED")
    confirmAction("Cancel and restore stock?", save);
  else await save();
};
act.toggleCustomer = (id) =>
  confirmAction("Change customer access?", async () => {
    await api(
      "admin/customers/" +
        id +
        "?active=" +
        !rows.find((x) => x.id == id).active,
      "PUT",
    );
    await act.route();
  });
act.removeAdmin = (id) =>
  confirmAction("Remove this listing?", async () => {
    await api("admin/" + section + "/" + id, "DELETE");
    await refresh();
  });
act.history = async (id) =>
  modal(
    "Stock history",
    table(
      ["Date", "Change", "Reason"],
      (await api("admin/inventory/" + id)).map((r) => [
        date(r.created_at),
        r.delta,
        esc(r.reason),
      ]),
    ),
  );
act.adjust = (id) =>
  modal(
    "Adjust inventory",
    `<form id="adjust" data-id="${id}">${field("delta", "Units to add or subtract", "number")}${field("reason", "Reason")}<button class="btn">Save</button></form>`,
  );
forms.adjust = async (b, f) => {
  await api("admin/inventory/adjust", "POST", {
    ...b,
    productId: f.dataset.id,
  });
  await refresh();
};
async function refresh() {
  act.close();
  await metadata();
  shell();
  toast("Changes saved");
  await act.route();
}
act.edit = async (id) => {
  let r = !id
    ? { active: true }
    : section === "products"
      ? await api("admin/products/" + id)
      : rows.find((x) => x.id == id);
  let input = (k, t = "text", attrs = "required") =>
      field(k, pretty(k), t, r[k] ?? "", attrs),
    check = (k) =>
      `<label class="row"><input name="${k}" type="checkbox" ${r[k] ? "checked" : ""}>${pretty(k)}</label>`;
  let html =
    section === "coupons"
      ? input("code") +
        select("kind", "Type", ["PERCENT", "FIXED"], r.kind) +
        ["amount", "minimum", "cap", "max_uses"]
          .map((k) => input(k, "number", 'required step="0.01" min="0"'))
          .join("") +
        input("expires", "date") +
        check("active")
      : input("name");
  if (["products", "categories"].includes(section)) {
    html +=
      `<label>Description<textarea name="description" required>${esc(r.description)}</textarea></label><label>Upload JPEG or PNG<input type="file" id="upload" accept="image/png,image/jpeg"></label>` +
      field(
        "urls",
        section === "products" ? "Images (comma separated)" : "Image",
        "text",
        r.images?.join(", ") || r.image,
      );
    if (section === "categories")
      html += select(
        "parent_id",
        "Parent",
        [["", "None"], ...ids(s.categories.filter((c) => c.id != id))],
        r.parent_id,
      );
    else
      html +=
        select("category_id", "Category", ids(s.categories), r.category_id) +
        select("brand_id", "Brand", ids(s.brands), r.brand_id) +
        input("specs") +
        field(
          "variants",
          "Options (comma separated)",
          "text",
          r.variants?.join(", "),
          "",
        ) +
        input("price", "number", 'required step=".01"') +
        input("original", "number", 'required step=".01"') +
        input("stock", "number") +
        check("active") +
        check("featured");
  }
  modal(
    id ? "Edit record" : "Add record",
    `<form id="record" data-id="${id}">${html}<button class="btn">Save</button></form>`,
  );
};
document.addEventListener("change", async (e) => {
  let file = e.target.files?.[0];
  if (!file || e.target.id !== "upload") return;
  let fd = new FormData();
  fd.append("file", file);
  let form = e.target.form,
    save = $("button", form);
  save.disabled = true;
  try {
    let { url } = await api("admin/images", "POST", fd);
    let input = form.elements.urls;
    input.value =
      section === "categories"
        ? url
        : [input.value, url].filter(Boolean).join(", ");
  } catch (err) {
    e.target.setCustomValidity(err.message);
    e.target.reportValidity();
    e.target.setCustomValidity("");
  } finally {
    save.disabled = false;
  }
});
forms.record = async (b, f) => {
  let id = f.dataset.id,
    split = (x) =>
      x
        .split(",")
        .map((x) => x.trim())
        .filter(Boolean);
  if (section === "products") {
    b.images = split(b.urls);
    b.variants = split(b.variants);
    b.featured = !!b.featured;
  }
  if (section === "categories") {
    b.image = b.urls;
    b.parent_id = b.parent_id || null;
  }
  delete b.urls;
  b.active = !!b.active;
  await api("admin/" + section + (id ? "/" + id : ""), id ? "PUT" : "POST", b);
  await refresh();
};
