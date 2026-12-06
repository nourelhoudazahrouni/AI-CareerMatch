// =====================================================
// charts.js — graphiques Chart.js adaptés au thème clair / sombre
// =====================================================

const chartInstances = {};

function themeColors() {
    const css = getComputedStyle(document.documentElement);
    const v = name => css.getPropertyValue(name).trim();
    return {
        brand: v("--brand"), text: v("--text-2"), muted: v("--muted"), border: v("--border"),
        palette: [v("--brand"), v("--success"), v("--warning"), v("--danger"), v("--info"), "#a78bfa", "#2dd4bf", "#f472b6"]
    };
}

/**
 * Dessine (ou redessine) un graphique dans un <canvas>.
 * type : "bar" | "horizontalBar" | "doughnut" | "line" ; data : { label: valeur }
 */
function drawChart(canvasId, type, data, options = {}) {
    const canvas = document.getElementById(canvasId);
    if (!canvas || !window.Chart) return null;
    if (chartInstances[canvasId]) chartInstances[canvasId].destroy();

    const c = themeColors();
    const labels = Object.keys(data);
    const values = Object.values(data);
    const horizontal = type === "horizontalBar";
    const isDoughnut = type === "doughnut";

    const dataset = {
        label: options.label || "",
        data: values,
        backgroundColor: isDoughnut ? (options.colors || c.palette) : c.brand,
        borderColor: type === "line" ? c.brand : (isDoughnut ? getComputedStyle(document.documentElement).getPropertyValue("--surface") : c.brand),
        borderWidth: isDoughnut ? 3 : (type === "line" ? 2 : 0),
        borderRadius: isDoughnut ? 0 : 6,
        tension: 0.35,
        fill: type === "line",
        pointRadius: type === "line" ? 3 : 0
    };
    if (type === "line") dataset.backgroundColor = c.brand + "22";

    chartInstances[canvasId] = new Chart(canvas, {
        type: horizontal ? "bar" : type,
        data: { labels, datasets: [dataset] },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            indexAxis: horizontal ? "y" : "x",
            animation: { duration: window.matchMedia("(prefers-reduced-motion: reduce)").matches ? 0 : 600 },
            plugins: {
                legend: { display: isDoughnut, position: "bottom", labels: { color: c.text, boxWidth: 12, padding: 14 } },
                tooltip: { padding: 10 }
            },
            scales: isDoughnut ? {} : {
                x: { ticks: { color: c.muted, precision: 0 }, grid: { color: c.border, display: !horizontal ? false : true } },
                y: { ticks: { color: c.muted, precision: 0 }, grid: { color: c.border, display: horizontal ? false : true }, beginAtZero: true }
            }
        }
    });
    return chartInstances[canvasId];
}

// Redessine les graphiques au changement de thème
document.addEventListener("themechange", () => {
    if (window.redrawCharts) window.redrawCharts();
});
