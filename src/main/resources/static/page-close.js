function closePage() {
    if (window.parent !== window && typeof window.parent.closeModal === "function") {
        window.parent.closeModal();
        return;
    }

    window.location.href = "/dashboard.html";
}
