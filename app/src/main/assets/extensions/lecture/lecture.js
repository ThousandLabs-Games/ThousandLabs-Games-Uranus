// Mode lecture d'Uranus : s'active uniquement sur ordre de l'application (canal privé),
// jamais à la demande d'une page. Tout se passe sur le téléphone : rien n'est envoyé ailleurs.
(function () {
  "use strict";
  if (window.top !== window) return;
  let original = null;

  function echapper(t) {
    return String(t).replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
  }

  function activer() {
    if (original !== null) return;
    let article = null;
    try {
      article = new Readability(document.cloneNode(true), { charThreshold: 300 }).parse();
    } catch (e) { article = null; }
    if (!article || !article.content) {
      afficherMessage("Cette page ne contient pas d'article lisible en mode lecture.");
      return;
    }
    original = true;
    let taille = 19;
    const sombre = matchMedia("(prefers-color-scheme: dark)").matches;
    // Le contenu de l'article est déjà nettoyé par Readability (scripts et attributs dangereux retirés).
    document.documentElement.innerHTML =
      '<head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>' +
      echapper(article.title || document.title) + "</title></head><body></body>";
    const style = document.createElement("style");
    style.textContent =
      ":root{--fond:" + (sombre ? "#061322" : "#F7F4EC") + ";--texte:" + (sombre ? "#E3F1F4" : "#1E2326") +
      ";--doux:" + (sombre ? "#9DB7C2" : "#5B6468") + ";--accent:" + (sombre ? "#5ED9D6" : "#00696B") + "}" +
      "html,body{margin:0;background:var(--fond);color:var(--texte)}" +
      "#u-barre{position:sticky;top:0;display:flex;gap:8px;align-items:center;padding:10px 14px;background:var(--fond);border-bottom:1px solid rgba(127,127,127,.25);font-family:system-ui,sans-serif;z-index:9}" +
      "#u-barre button{border:1px solid rgba(127,127,127,.35);background:transparent;color:var(--texte);border-radius:10px;padding:8px 12px;font-size:15px}" +
      "#u-barre span{flex:1;color:var(--doux);font-size:13px}" +
      "main{max-width:720px;margin:0 auto;padding:18px 20px 80px;font-family:Georgia,'Noto Serif',serif;line-height:1.65}" +
      "h1{font-family:system-ui,sans-serif;line-height:1.25;margin:.4em 0 .2em}" +
      ".u-meta{color:var(--doux);font-family:system-ui,sans-serif;font-size:14px;margin-bottom:1.4em}" +
      "main img,main video,main figure{max-width:100%;height:auto}" +
      "main a{color:var(--accent)} main pre{white-space:pre-wrap;overflow-x:auto} main blockquote{border-left:3px solid var(--accent);margin-left:0;padding-left:14px;color:var(--doux)}";
    document.head.appendChild(style);
    const barre = document.createElement("div");
    barre.id = "u-barre";
    const fermer = document.createElement("button"); fermer.textContent = "Quitter la lecture";
    const moins = document.createElement("button"); moins.textContent = "A-";
    const plus = document.createElement("button"); plus.textContent = "A+";
    const minutes = Math.max(1, Math.round((article.length || 0) / 1100));
    const info = document.createElement("span"); info.textContent = minutes + " min de lecture";
    barre.append(fermer, info, moins, plus);
    const main = document.createElement("main");
    const titre = document.createElement("h1"); titre.textContent = article.title || "";
    const meta = document.createElement("div"); meta.className = "u-meta";
    meta.textContent = [article.byline, article.siteName].filter(Boolean).join(" · ");
    const corps = document.createElement("div");
    corps.innerHTML = article.content;
    corps.querySelectorAll("script,iframe,object,embed,form").forEach((n) => n.remove());
    corps.querySelectorAll("*").forEach((n) => {
      for (const a of Array.from(n.attributes)) {
        if (/^on/i.test(a.name) || (/^(href|src)$/i.test(a.name) && /^\s*javascript:/i.test(a.value))) n.removeAttribute(a.name);
      }
    });
    main.append(titre, meta, corps);
    document.body.append(barre, main);
    // Taille mémorisée dans l'espace privé de l'extension, invisible pour les sites.
    const appliquer = (enregistrer) => {
      main.style.fontSize = taille + "px";
      if (enregistrer) browser.storage.local.set({ taille: taille }).catch(() => {});
    };
    appliquer(false);
    browser.storage.local.get("taille").then((r) => {
      const t = parseInt(r && r.taille, 10);
      if (t >= 14 && t <= 30) { taille = t; appliquer(false); }
    }).catch(() => {});
    moins.onclick = () => { taille = Math.max(14, taille - 1); appliquer(true); };
    plus.onclick = () => { taille = Math.min(30, taille + 1); appliquer(true); };
    fermer.onclick = () => { location.reload(); };
    window.scrollTo(0, 0);
  }

  function afficherMessage(texte) {
    const d = document.createElement("div");
    d.textContent = texte;
    d.style.cssText = "position:fixed;left:16px;right:16px;bottom:24px;padding:14px 16px;border-radius:12px;background:#0D2233;color:#E3F1F4;font:15px system-ui,sans-serif;z-index:2147483647;box-shadow:0 6px 24px rgba(0,0,0,.35)";
    document.documentElement.appendChild(d);
    setTimeout(() => d.remove(), 3500);
  }

  try {
    const port = browser.runtime.connectNative("uranus");
    port.onMessage.addListener((m) => { if (m && m.cmd === "lecture") activer(); });
  } catch (e) { /* hors d'Uranus */ }
})();
