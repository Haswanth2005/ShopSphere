import {
  $,
  state as s,
  act,
  forms,
  api,
  esc,
  money,
  photo,
  icon,
  btn,
  icons,
} from "./api.js";
const assistant = $("#assistant");
let history = [],
  previous = [];
function draw(open = false) {
  assistant.innerHTML = open
    ? `<div class="chat panel"><div class="between"><h3>${icon("sparkles")} Shopping assistant</h3>${btn("hideChat", icon("x", 18), "", "plain", "Close assistant")}</div>
<div class="messages"><p>Ask about products, compare the first two results, or check your order. Avoid sharing personal details.</p>${history.join("")}</div>
<form id="ask" class="inline"><input name="message" maxlength="400" required aria-label="Message" placeholder="Laptops under ₹60,000"><button class="btn" aria-label="Send">${icon("send", 18)}</button></form></div>`
    : btn(
        "chat",
        icon("message-circle", 25),
        "",
        "chatBtn",
        "Shopping assistant",
      );
  icons();
  if (open) {
    let m = $(".messages");
    m.scrollTop = m.scrollHeight;
    $("#ask input").focus();
  }
}
act.chat = () => draw(true);
act.hideChat = () => draw(false);
act.clearChat = () => {
  history = [];
  previous = [];
  draw();
};
forms.ask = async ({ message }) => {
  let me = s.me?.id;
  history.push('<p class="question">' + esc(message) + "</p>");
  draw(true);
  $("#ask input").disabled = true;
  $("#ask button").disabled = true;
  try {
    const r = await api("assistant", "POST", { message, previous });
    if (me !== s.me?.id) return;
    previous = r.products.map((x) => x.id);
    history.push(
      "<p>" +
        esc(r.answer) +
        "</p>" +
        r.products
          .map(
            (p) =>
              `<a class="cartline" href="#product/${p.id}" data-do="hideChat">${photo(p.image)}<div>${esc(p.name)} · ${money(p.price)}<br><small>${esc(p.specs)} · ${p.stock} left</small></div></a>`,
          )
          .join(""),
    );
  } catch {
    history.push("<p>Assistant unavailable. Try the store search.</p>");
  }
  history = history.slice(-24);
  if ($("#ask")) draw(true);
};
draw();
