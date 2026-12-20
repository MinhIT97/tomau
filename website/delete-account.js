(function () {
  "use strict";
  const form = document.getElementById("deleteForm");
  if (!form) return;

  const emailEl = document.getElementById("delEmail");
  const passEl = document.getElementById("delPass");
  const out = document.getElementById("delResult");

  form.addEventListener("submit", async function (e) {
    e.preventDefault();
    const email = emailEl.value.trim();
    const password = passEl.value;
    out.className = "del-result";
    out.textContent = "Đang xử lý...";

    try {
      const payload = password ? { email, password } : { email };
      const res = await fetch("/api/v1/public/delete-account", {
        method: "POST",
        headers: { "content-type": "application/json" },
        body: JSON.stringify(payload)
      });
      const data = await res.json();
      if (!res.ok) {
        out.className = "del-result del-err";
        out.textContent = data.error || "Không thể gửi yêu cầu.";
        return;
      }
      out.className = "del-result del-ok";
      out.textContent = data.message;
      passEl.value = "";
    } catch {
      out.className = "del-result del-muted";
      out.textContent =
        "Máy chủ Cloud chưa bật hoặc đang chạy tĩnh offline. Phiên bản 1.0 offline không lưu dữ liệu trên máy chủ — vui lòng xóa trong app theo mục 2 hoặc gửi email hỗ trợ.";
    }
  });
})();
