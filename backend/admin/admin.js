(function () {
  "use strict";

  const loginView = document.getElementById("loginView");
  const dashView = document.getElementById("dashView");
  const loginForm = document.getElementById("loginForm");
  const adminKeyInput = document.getElementById("adminKeyInput");
  const loginErr = document.getElementById("loginErr");

  const logoutBtn = document.getElementById("logoutBtn");
  const refreshBtn = document.getElementById("refreshBtn");
  const visFilter = document.getElementById("visFilter");
  const filterWrap = document.getElementById("filterWrap");
  const statsEl = document.getElementById("stats");
  const gridEl = document.getElementById("grid");
  const deletionsWrap = document.getElementById("deletionsWrap");
  const deletionsBody = document.getElementById("deletionsBody");
  const dashErr = document.getElementById("dashErr");

  const tabArtworks = document.getElementById("tabArtworks");
  const tabDeletions = document.getElementById("tabDeletions");

  const modalBackdrop = document.getElementById("modalBackdrop");
  const modalImg = document.getElementById("modalImg");
  const modalClose = document.getElementById("modalClose");

  let activeTab = "artworks";

  async function api(path, opts = {}) {
    const res = await fetch(path, {
      credentials: "same-origin",
      ...opts,
      headers: {
        ...(opts.body ? { "content-type": "application/json" } : {}),
        ...(opts.headers || {})
      }
    });
    const data = await res.json().catch(() => ({}));
    if (res.status === 401) {
      showLogin();
      throw new Error(data.error || "Phiên đăng nhập đã hết hạn");
    }
    if (!res.ok) {
      throw new Error(data.error || "Lỗi HTTP " + res.status);
    }
    return data;
  }

  function showLogin() {
    dashView.classList.add("hidden");
    loginView.classList.remove("hidden");
  }

  function showDashboard() {
    loginView.classList.add("hidden");
    dashView.classList.remove("hidden");
  }

  function renderStats(s) {
    statsEl.replaceChildren();
    const items = [
      ["Phụ huynh", s.parentsCount],
      ["Hồ sơ bé", s.childrenCount],
      ["Tổng số tranh", s.artworksCount],
      ["Chờ kiểm duyệt", s.pendingReviewCount],
      ["Đã duyệt công khai", s.approvedCount]
    ];
    for (const [label, val] of items) {
      const card = document.createElement("div");
      card.className = "stat-card";
      const v = document.createElement("div");
      v.className = "stat-val";
      v.textContent = String(val);
      const l = document.createElement("div");
      l.className = "stat-lbl";
      l.textContent = label;
      card.append(v, l);
      statsEl.appendChild(card);
    }
  }

  function renderArtworks(items) {
    gridEl.replaceChildren();
    if (!items.length) {
      const empty = document.createElement("div");
      empty.className = "meta";
      empty.textContent = "Không có bức tranh nào trong mục này.";
      gridEl.appendChild(empty);
      return;
    }

    for (const item of items) {
      const card = document.createElement("div");
      card.className = "card";

      const img = document.createElement("img");
      img.src = item.compositeUrl;
      img.alt = item.titleVi;
      img.addEventListener("click", () => {
        modalImg.src = item.compositeUrl;
        modalBackdrop.classList.remove("hidden");
      });

      const title = document.createElement("strong");
      title.textContent = `${item.titleVi} · ${item.childAvatarEmoji} ${item.childNickname}`;

      const meta = document.createElement("div");
      meta.className = "meta";
      meta.textContent = `${item.visibility} · ♥ ${item.likesCount} · 👏 ${item.cheersCount}`;

      const actions = document.createElement("div");
      actions.className = "actions";

      const approveBtn = document.createElement("button");
      approveBtn.className = "btn-approve";
      approveBtn.textContent = "Duyệt";
      approveBtn.addEventListener("click", () => decideArtwork(item.id, "APPROVED"));

      const rejectBtn = document.createElement("button");
      rejectBtn.className = "btn-reject";
      rejectBtn.textContent = "Từ chối";
      rejectBtn.addEventListener("click", () => decideArtwork(item.id, "REJECTED"));

      const delBtn = document.createElement("button");
      delBtn.className = "btn-delete";
      delBtn.textContent = "Xóa";
      delBtn.addEventListener("click", () => deleteArtwork(item.id));

      actions.append(approveBtn, rejectBtn, delBtn);
      card.append(img, title, meta, actions);
      gridEl.appendChild(card);
    }
  }

  function renderDeletions(requests) {
    deletionsBody.replaceChildren();
    if (!requests.length) {
      const tr = document.createElement("tr");
      const td = document.createElement("td");
      td.colSpan = 5;
      td.textContent = "Chưa có yêu cầu xóa dữ liệu nào.";
      tr.appendChild(td);
      deletionsBody.appendChild(tr);
      return;
    }

    for (const req of requests) {
      const tr = document.createElement("tr");

      const tdEmail = document.createElement("td");
      tdEmail.textContent = req.parentEmail;

      const tdSource = document.createElement("td");
      tdSource.textContent = req.source;

      const tdStatus = document.createElement("td");
      const badge = document.createElement("span");
      badge.className = req.status === "COMPLETED" ? "badge badge-done" : "badge badge-pending";
      badge.textContent = req.status;
      tdStatus.appendChild(badge);

      const tdDate = document.createElement("td");
      tdDate.textContent = new Date(req.requestedAt).toLocaleString("vi-VN");

      const tdAct = document.createElement("td");
      if (req.status !== "COMPLETED") {
        const btn = document.createElement("button");
        btn.className = "btn-primary";
        btn.textContent = "Xác nhận xóa ngay";
        btn.addEventListener("click", () => completeDeletion(req.id));
        tdAct.appendChild(btn);
      } else {
        tdAct.textContent = "Đã hoàn tất";
      }

      tr.append(tdEmail, tdSource, tdStatus, tdDate, tdAct);
      deletionsBody.appendChild(tr);
    }
  }

  async function loadDashboard() {
    dashErr.textContent = "";
    try {
      const stats = await api("/api/v1/admin/stats");
      renderStats(stats);
      if (activeTab === "artworks") {
        gridEl.classList.remove("hidden");
        deletionsWrap.classList.add("hidden");
        filterWrap.classList.remove("hidden");
        const list = await api(`/api/v1/admin/artworks?visibility=${encodeURIComponent(visFilter.value)}`);
        renderArtworks(list.items || []);
      } else {
        gridEl.classList.add("hidden");
        filterWrap.classList.add("hidden");
        deletionsWrap.classList.remove("hidden");
        const del = await api("/api/v1/admin/deletions");
        renderDeletions(del.requests || []);
      }
    } catch (err) {
      dashErr.textContent = err.message;
    }
  }

  async function decideArtwork(id, decision) {
    try {
      await api(`/api/v1/admin/artworks/${encodeURIComponent(id)}/decision`, {
        method: "POST",
        body: JSON.stringify({ decision })
      });
      await loadDashboard();
    } catch (err) {
      dashErr.textContent = err.message;
    }
  }

  async function deleteArtwork(id) {
    if (!window.confirm("Xóa vĩnh viễn bức tranh này và file PNG trên máy chủ?")) return;
    try {
      await api(`/api/v1/admin/artworks/${encodeURIComponent(id)}`, { method: "DELETE" });
      await loadDashboard();
    } catch (err) {
      dashErr.textContent = err.message;
    }
  }

  async function completeDeletion(id) {
    if (!window.confirm("Xác nhận xóa tài khoản phụ huynh khớp email này (nếu có) và đóng yêu cầu?")) return;
    try {
      await api(`/api/v1/admin/deletions/${encodeURIComponent(id)}/complete`, { method: "POST" });
      await loadDashboard();
    } catch (err) {
      dashErr.textContent = err.message;
    }
  }

  loginForm.addEventListener("submit", async (e) => {
    e.preventDefault();
    loginErr.textContent = "";
    try {
      await api("/api/v1/admin/login", {
        method: "POST",
        body: JSON.stringify({ adminKey: adminKeyInput.value })
      });
      adminKeyInput.value = "";
      showDashboard();
      await loadDashboard();
    } catch (err) {
      loginErr.textContent = err.message;
    }
  });

  logoutBtn.addEventListener("click", async () => {
    await fetch("/api/v1/admin/logout", { method: "POST", credentials: "same-origin" }).catch(() => {});
    showLogin();
  });

  refreshBtn.addEventListener("click", loadDashboard);
  visFilter.addEventListener("change", loadDashboard);

  tabArtworks.addEventListener("click", () => {
    activeTab = "artworks";
    tabArtworks.classList.add("active");
    tabDeletions.classList.remove("active");
    loadDashboard();
  });

  tabDeletions.addEventListener("click", () => {
    activeTab = "deletions";
    tabDeletions.classList.add("active");
    tabArtworks.classList.remove("active");
    loadDashboard();
  });

  modalClose.addEventListener("click", () => modalBackdrop.classList.add("hidden"));
  modalBackdrop.addEventListener("click", (e) => {
    if (e.target === modalBackdrop) modalBackdrop.classList.add("hidden");
  });

  // Boot check: check HttpOnly session cookie
  fetch("/api/v1/admin/me", { credentials: "same-origin" })
    .then((r) => {
      if (r.ok) {
        showDashboard();
        loadDashboard();
      } else {
        showLogin();
      }
    })
    .catch(showLogin);
})();
