(function () {
  "use strict";
  if (window.__RG_OPPO_INJECTED) return;
  window.__RG_OPPO_INJECTED = true;
  var DEFAULT_CFG = {"configVersion":3,"enabled":true,"permanentShortsBlock":true,"filterMode":"ai","hideNonReadingOnHome":true,"allowedChannels":["Reader's Books Club","NCERT Official","@KhanAcademy","Quick Tricks By Sahil Sir","Science Magnet","KD Live","Abhinay Maths","StudyIQ IAS","Vidyagram","SACHIN ACADEMY"],"studyStrongSignals":["rrb","ntpc","group d","railway exam","railway maths","station master","ssc","cgl","chsl","mts","upsc","ias","ips","pcs","bpsc","uppsc","ibps","sbi po","banking exam","neet","jee","cuet","gate","nda","cds","ctet","tet","ncert","cbse","pyq","previous year","mock test","practice set","marathon class","one shot","sure shot questions","most repeated","important questions","syllabus","revision","crash course","foundation batch","comprehension","trigonometry","mensuration","percentage","number system","static gk","current affairs","general science","indian polity","modern history","english grammar","reasoning tricks","maths tricks","reading","audiobook","book summary","book review","books club","booktube","library","literature","editorial analysis","newspaper reading","study with me","python tutorial","javascript tutorial","dsa","algorithm"],"studyChannelSignals":["academy","classes","institute","coaching","maths","math","science","study","exam","exams","wallah","pathshala","gurukul","vidyagram","magnet","tricks","wizard","sphere","kd live","abhinay","sahil sir","aditya ranjan","neetu","rakesh yadav","gagan pratap","khan sir","khan academy","drishti","utkarsh","exampur","rojgar with ankit","adda247","testbook","unacademy","wifistudy","parcham","vedantu","allen","aakash","ncert","book","books","reader","library","editorial","education","learning","tutorial","school","college","university","sir"],"distractionSignals":["vlog","vlogs","daily vlog","prank","pranks","roast","comedy","funny","meme","memes","gaming","gamer","gameplay","bgmi","pubg","free fire","minecraft","gta 5","gta v","esports","reaction","24 hours challenge","unboxing","gossip","official trailer","official music video","full song","lyrical video","dj remix","party song","whatsapp status","tiktok","reels","shorts","bigg boss","cricket highlights","ipl highlights","bollywood masala","standup comedy","dance video","bhojpuri song"],"passwordHash":"c5b013f3e529d9c882bc7f60b6a7e213f366f95a69f9053d24adff30875e3687"};

  function getCfg() {
    try {
      if (window.ReadingGuardAndroid && window.ReadingGuardAndroid.getConfigJson) {
        return Object.assign({}, DEFAULT_CFG, JSON.parse(window.ReadingGuardAndroid.getConfigJson()));
      }
    } catch (e) {}
    return DEFAULT_CFG;
  }

  var processed = new WeakSet();
  var scanTimer = null;

  function classify(ch, title) {
    var cfg = getCfg();
    if (!cfg.enabled) return true;
    var cn = (ch || "").toLowerCase().trim();
    var ct = (title || "").toLowerCase().trim();
    if (!cn && !ct) return null;
    var list = cfg.allowedChannels || [];
    for (var i = 0; i < list.length; i++) {
      var t = list[i].toLowerCase().replace(/^@/, "").trim();
      if (t && (cn.includes(t) || (cn.length > 2 && t.includes(cn)))) return true;
    }
    if (cfg.filterMode === "strict") return false;
    var all = cn + " " + ct;
    var badList = cfg.distractionSignals || [];
    for (var b = 0; b < badList.length; b++) {
      if (badList[b] && all.includes(badList[b])) return false;
    }
    var score = 0;
    var chSig = cfg.studyChannelSignals || [];
    for (var c = 0; c < chSig.length; c++) {
      if (chSig[c] && cn.includes(chSig[c])) score += 3;
    }
    var stSig = cfg.studyStrongSignals || [];
    for (var s = 0; s < stSig.length; s++) {
      if (stSig[s] && all.includes(stSig[s])) score += 3;
    }
    if (/\b(rrb|ssc|upsc|neet|jee|ncert|pyq|mcq|ntpc|cgl|class\s*\d+|chapter\s*\d+)\b/i.test(all)) score += 3;
    return score >= 3;
  }

  function scanFeed() {
    scanTimer = null;
    var cfg = getCfg();
    document.documentElement.classList.toggle("rg-block-shorts", Boolean(cfg.permanentShortsBlock || cfg.enabled));
    if (location.pathname.startsWith("/shorts") && (cfg.permanentShortsBlock || cfg.enabled)) {
      if (window.ReadingGuardAndroid && window.ReadingGuardAndroid.onShortsBlocked) {
        window.ReadingGuardAndroid.onShortsBlocked();
      }
      location.replace("https://m.youtube.com/");
      return;
    }
    if (!cfg.enabled) {
      document.querySelectorAll(".rg-hidden-card").forEach(function (el) { el.classList.remove("rg-hidden-card"); });
      var ov0 = document.getElementById("rg-block-overlay");
      if (ov0) ov0.remove();
      return;
    }
    if (location.pathname === "/watch") {
      var chEl = document.querySelector("ytm-slim-owner-renderer .slim-owner-channel-name, .slim-owner-icon-and-title h2");
      var tEl = document.querySelector(".slim-video-information-title");
      var ch = chEl ? chEl.textContent.trim() : "";
      var tt = tEl ? tEl.textContent.trim() : document.title;
      var ok = classify(ch, tt);
      if (ok === false) {
        document.querySelectorAll("video").forEach(function (v) {
          try { v.pause(); v.muted = true; } catch (e) {}
        });
        if (window.ReadingGuardAndroid && window.ReadingGuardAndroid.onVideoBlocked) {
          window.ReadingGuardAndroid.onVideoBlocked(ch || "Unknown Channel", tt);
        }
        if (!document.getElementById("rg-block-overlay")) {
          var ov = document.createElement("div");
          ov.id = "rg-block-overlay";
          var card = document.createElement("div");
          card.className = "rg-card";
          var h3 = document.createElement("h3");
          h3.style.margin = "0 0 8px";
          h3.textContent = "Non-Study Channel Blocked";
          var p = document.createElement("p");
          p.style.cssText = "font-size:13px;color:#94a3b8;margin:0 0 12px;";
          p.textContent = (ch || "Channel") + " Study AI me verified nahi hai.";
          var btn = document.createElement("button");
          btn.className = "rg-btn-primary";
          btn.textContent = "Study Homepage Par Wapas Jayein";
          btn.addEventListener("click", function () { location.replace("https://m.youtube.com/"); });
          card.appendChild(h3);
          card.appendChild(p);
          card.appendChild(btn);
          ov.appendChild(card);
          document.body.appendChild(ov);
        }
      }
      return;
    }
    var existingOv = document.getElementById("rg-block-overlay");
    if (existingOv) existingOv.remove();
    var cards = document.querySelectorAll("ytm-rich-item-renderer, ytm-video-with-context-renderer, ytm-compact-video-renderer");
    cards.forEach(function (card) {
      if (processed.has(card)) return;
      var tEl = card.querySelector(".media-item-headline, h3, h4");
      var cEl = card.querySelector(".ytm-badge-and-byline-item-byline, .compact-media-item-byline, .subhead");
      var title = tEl ? tEl.textContent.trim() : "";
      var ch = cEl ? cEl.textContent.trim() : "";
      if (!title || title.length < 3) return;
      processed.add(card);
      if (classify(ch, title) === false) card.classList.add("rg-hidden-card");
    });
  }

  function scheduleScan() {
    if (document.hidden || scanTimer) return;
    scanTimer = setTimeout(scanFeed, 180);
  }

  var obs = new MutationObserver(scheduleScan);
  obs.observe(document.documentElement, { childList: true, subtree: true });
  window.addEventListener("popstate", scheduleScan);
  document.addEventListener("visibilitychange", function () { if (!document.hidden) scheduleScan(); });
  scanFeed();
})();