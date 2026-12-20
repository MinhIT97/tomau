(function () {
  "use strict";
  const form = document.getElementById("deleteForm");
  if (!form) return;

  const syncCodeEl = document.getElementById("delSyncCode");
  const out = document.getElementById("delResult");

  form.addEventListener("submit", async function (e) {
    e.preventDefault();
    const syncCode = syncCodeEl.value.trim().toUpperCase();
    out.className = "del-result";
    out.textContent = "Đang xóa dữ liệu theo mã...";

    try {
      const res = await fetch("/api/v1/public/delete-family", {
        method: "POST",
        headers: { "content-type": "application/json" },
        body: JSON.stringify({ syncCode })
      });
      const data = await res.json();
      if (!res.ok) {
        out.className = "del-result del-err";
        out.textContent = data.error || "Không thể xóa dữ liệu theo mã này.";
        return;
      }
      out.className = "del-result del-ok";
      out.textContent = data.message;
      syncCodeEl.value = "";
    } catch {
      out.className = "del-result del-muted";
      out.textContent =
        "Máy chủ đồng bộ chưa bật hoặc đang chạy tĩnh offline. Phiên bản 1.0 offline không lưu dữ liệu trên máy chủ — vui lòng xóa trong app theo mục 2.";
    }
  });
})();
