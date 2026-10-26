// 仅用于确认操作；后端独立校验所有请求。
document.querySelectorAll("form[data-confirm]").forEach(function (form) {
    form.addEventListener("submit", function (event) {
        if (!window.confirm(form.dataset.confirm)) {
            event.preventDefault();
        }
    });
});

document.querySelectorAll("[data-back]").forEach(function (button) {
    button.addEventListener("click", function () {
        window.history.back();
    });
});
