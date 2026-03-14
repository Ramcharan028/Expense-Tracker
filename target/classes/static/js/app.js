const apiBaseUrl = "/transactions";
const aiApiBaseUrl = "/ai";

const transactionForm = document.getElementById("transactionForm");
const cancelEditBtn = document.getElementById("cancelEditBtn");
const refreshBtn = document.getElementById("refreshBtn");
const suggestCategoryBtn = document.getElementById("suggestCategoryBtn");
const messageBox = document.getElementById("messageBox");
const transactionTableBody = document.getElementById("transactionTableBody");
const categorySummary = document.getElementById("categorySummary");
const monthlySummary = document.getElementById("monthlySummary");
const aiInsights = document.getElementById("aiInsights");
const aiAlerts = document.getElementById("aiAlerts");
const formHeading = document.getElementById("formHeading");
const categoryHint = document.getElementById("categoryHint");

let categoryChart;

document.getElementById("date").value = new Date().toISOString().split("T")[0];

transactionForm.addEventListener("submit", handleFormSubmit);
cancelEditBtn.addEventListener("click", resetForm);
refreshBtn.addEventListener("click", loadDashboard);
suggestCategoryBtn.addEventListener("click", suggestCategory);

loadDashboard();

async function handleFormSubmit(event) {
    event.preventDefault();

    const transactionId = document.getElementById("transactionId").value;
    const payload = {
        title: document.getElementById("title").value.trim(),
        category: document.getElementById("category").value,
        type: document.getElementById("type").value,
        amount: Number(document.getElementById("amount").value),
        date: document.getElementById("date").value,
        description: document.getElementById("description").value.trim()
    };

    const isEdit = transactionId !== "";
    const url = isEdit ? `${apiBaseUrl}/${transactionId}` : apiBaseUrl;
    const method = isEdit ? "PUT" : "POST";

    try {
        const response = await fetch(url, {
            method,
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify(payload)
        });

        if (!response.ok) {
            throw new Error("Unable to save transaction");
        }

        showMessage(isEdit ? "Transaction updated successfully." : "Transaction added successfully.");
        resetForm();
        await loadDashboard();
    } catch (error) {
        showMessage(error.message, true);
    }
}

async function loadDashboard() {
    try {
        const [
            transactionsResult,
            balanceResult,
            categoriesResult,
            monthsResult,
            predictionResult,
            insightsResult
        ] = await Promise.allSettled([
            fetchJson(apiBaseUrl),
            fetchJson(`${apiBaseUrl}/summary/balance`),
            fetchJson(`${apiBaseUrl}/summary/category-expenses`),
            fetchJson(`${apiBaseUrl}/summary/monthly-expenses`),
            fetchJson(`${aiApiBaseUrl}/prediction`),
            fetchJson(`${aiApiBaseUrl}/insights`)
        ]);

        if (transactionsResult.status === "fulfilled") {
            renderTransactions(transactionsResult.value);
        } else {
            throw new Error("Unable to load transactions");
        }

        if (balanceResult.status === "fulfilled") {
            renderBalance(balanceResult.value);
        } else {
            showMessage("Balance summary unavailable.", true);
        }

        if (categoriesResult.status === "fulfilled") {
            renderCategorySummary(categoriesResult.value);
            renderCategoryChart(categoriesResult.value);
        } else {
            renderCategorySummary([]);
            renderCategoryChart([]);
        }

        if (monthsResult.status === "fulfilled") {
            renderMonthlySummary(monthsResult.value);
        } else {
            renderMonthlySummary([]);
        }

        if (predictionResult.status === "fulfilled") {
            renderPrediction(predictionResult.value);
        } else {
            document.getElementById("predictedExpenseAmount").textContent = "Rs 0.00";
            document.getElementById("predictionMeta").textContent = "AI prediction unavailable right now.";
        }

        if (insightsResult.status === "fulfilled") {
            renderInsights(insightsResult.value);
        } else {
            renderInsights({insights: [], unusualSpendingAlerts: []});
        }
    } catch (error) {
        showMessage("Failed to load dashboard data.", true);
    }
}

async function fetchJson(url) {
    const response = await fetch(url);
    if (!response.ok) {
        throw new Error("Request failed");
    }
    return response.json();
}

function renderTransactions(transactions) {
    transactionTableBody.innerHTML = "";

    if (transactions.length === 0) {
        transactionTableBody.innerHTML = `
            <tr>
                <td colspan="7">No transactions found. Add your first income or expense.</td>
            </tr>
        `;
        return;
    }

    transactions.forEach((transaction) => {
        const row = document.createElement("tr");
        row.innerHTML = `
            <td>${escapeHtml(transaction.title)}</td>
            <td>${formatLabel(transaction.category)}</td>
            <td class="${transaction.type === "INCOME" ? "type-income" : "type-expense"}">${formatLabel(transaction.type)}</td>
            <td>Rs ${Number(transaction.amount).toFixed(2)}</td>
            <td>${transaction.date}</td>
            <td>${escapeHtml(transaction.description || "-")}</td>
            <td>
                <div class="action-group">
                    <button class="edit-btn" data-id="${transaction.id}">Edit</button>
                    <button class="delete-btn" data-id="${transaction.id}">Delete</button>
                </div>
            </td>
        `;
        transactionTableBody.appendChild(row);
    });

    document.querySelectorAll(".edit-btn").forEach((button) => {
        button.addEventListener("click", () => populateFormForEdit(button.dataset.id, transactions));
    });

    document.querySelectorAll(".delete-btn").forEach((button) => {
        button.addEventListener("click", () => deleteTransaction(button.dataset.id));
    });
}

function renderBalance(balance) {
    document.getElementById("balanceAmount").textContent = `Rs ${Number(balance.balance).toFixed(2)}`;
    document.getElementById("incomeAmount").textContent = `Rs ${Number(balance.totalIncome).toFixed(2)}`;
    document.getElementById("expenseAmount").textContent = `Rs ${Number(balance.totalExpense).toFixed(2)}`;
}

function renderPrediction(prediction) {
    document.getElementById("predictedExpenseAmount").textContent = `Rs ${Number(prediction.predictedMonthlyExpense).toFixed(2)}`;
    document.getElementById("predictionMeta").textContent =
        prediction.trainingMonths > 0
            ? `${prediction.model} trained on ${prediction.trainingMonths} month(s) up to ${prediction.basedOnMonth}.`
            : "Add expenses across at least one month to generate a prediction.";
}

function renderCategorySummary(items) {
    categorySummary.innerHTML = "";
    items.forEach((item) => {
        const box = document.createElement("div");
        box.className = "summary-item";
        box.innerHTML = `
            <span>${formatLabel(item.category)}</span>
            <strong>Rs ${Number(item.amount).toFixed(2)}</strong>
        `;
        categorySummary.appendChild(box);
    });
}

function renderCategoryChart(items) {
    const canvas = document.getElementById("categoryChart");
    const emptyState = document.getElementById("categoryChartEmpty");

    if (!canvas || !emptyState) {
        return;
    }

    if (typeof Chart === "undefined") {
        emptyState.style.display = "block";
        emptyState.textContent = "Chart library did not load. Please refresh the page.";
        return;
    }

    const labels = items.map((item) => formatLabel(item.category));
    const values = items.map((item) => Number(item.amount));
    const total = values.reduce((sum, value) => sum + value, 0);

    if (total <= 0) {
        emptyState.style.display = "block";
        emptyState.textContent = "Add a few expenses to see the category chart.";
        if (categoryChart) {
            categoryChart.destroy();
            categoryChart = null;
        }
        return;
    }

    emptyState.style.display = "none";

    if (categoryChart) {
        categoryChart.destroy();
    }

    categoryChart = new Chart(canvas, {
        type: "doughnut",
        data: {
            labels,
            datasets: [{
                label: "Expense Amount",
                data: values,
                backgroundColor: ["#d97706", "#0f766e", "#2563eb", "#b91c1c", "#7c3aed"],
                borderWidth: 0
            }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            plugins: {
                legend: {
                    position: "bottom"
                },
                tooltip: {
                    callbacks: {
                        label: (tooltipItem) => {
                            const value = Number(tooltipItem.raw || 0);
                            return `${tooltipItem.label}: Rs ${value.toFixed(2)}`;
                        }
                    }
                }
            },
            cutout: "60%"
        }
    });
}

function renderInsights(data) {
    aiInsights.innerHTML = "";
    aiAlerts.innerHTML = "";

    const insights = data.insights.length > 0
        ? data.insights
        : ["No AI insights yet. Add more expenses to build a stronger history."];

    insights.forEach((item) => {
        aiInsights.appendChild(createSummaryItem(item));
    });

    const alerts = data.unusualSpendingAlerts.length > 0
        ? data.unusualSpendingAlerts
        : ["No unusual spending alerts right now."];

    alerts.forEach((item) => {
        aiAlerts.appendChild(createSummaryItem(item));
    });

    document.getElementById("alertCount").textContent = data.unusualSpendingAlerts.length;
}

function renderMonthlySummary(items) {
    monthlySummary.innerHTML = "";

    if (items.length === 0) {
        monthlySummary.innerHTML = "<div class=\"summary-item\"><span>No expense data available yet.</span><strong>Rs 0.00</strong></div>";
        return;
    }

    items.forEach((item) => {
        const box = document.createElement("div");
        box.className = "summary-item";
        box.innerHTML = `
            <span>${item.month}</span>
            <strong>Rs ${Number(item.totalExpense).toFixed(2)}</strong>
        `;
        monthlySummary.appendChild(box);
    });
}

function populateFormForEdit(transactionId, transactions) {
    const transaction = transactions.find((item) => item.id === Number(transactionId));
    if (!transaction) {
        return;
    }

    document.getElementById("transactionId").value = transaction.id;
    document.getElementById("title").value = transaction.title;
    document.getElementById("category").value = transaction.category;
    document.getElementById("type").value = transaction.type;
    document.getElementById("amount").value = transaction.amount;
    document.getElementById("date").value = transaction.date;
    document.getElementById("description").value = transaction.description || "";
    formHeading.textContent = "Edit Transaction";
    showMessage("Edit mode enabled. Update the fields and save.");
    window.scrollTo({top: 0, behavior: "smooth"});
}

async function deleteTransaction(transactionId) {
    const confirmed = window.confirm("Delete this transaction?");
    if (!confirmed) {
        return;
    }

    try {
        const response = await fetch(`${apiBaseUrl}/${transactionId}`, {
            method: "DELETE"
        });

        if (!response.ok) {
            throw new Error("Unable to delete transaction");
        }

        showMessage("Transaction deleted successfully.");
        if (document.getElementById("transactionId").value === transactionId) {
            resetForm();
        }
        await loadDashboard();
    } catch (error) {
        showMessage(error.message, true);
    }
}

async function suggestCategory() {
    const title = document.getElementById("title").value.trim();
    const description = document.getElementById("description").value.trim();

    if (!title) {
        showMessage("Enter a title before asking for an AI category suggestion.", true);
        return;
    }

    try {
        const response = await fetch(`${aiApiBaseUrl}/categorize`, {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify({title, description})
        });

        if (!response.ok) {
            throw new Error("Unable to generate an AI category suggestion.");
        }

        const result = await response.json();
        document.getElementById("category").value = result.category;
        categoryHint.textContent = `AI suggestion: ${formatLabel(result.category)}. ${result.reason}`;
        showMessage("AI category suggestion applied.");
    } catch (error) {
        showMessage(error.message, true);
    }
}

function resetForm() {
    transactionForm.reset();
    document.getElementById("transactionId").value = "";
    document.getElementById("date").value = new Date().toISOString().split("T")[0];
    formHeading.textContent = "Add Transaction";
    categoryHint.textContent = "Choose Auto / Others to let the AI suggest a category for expense items.";
    showMessage("");
}

function showMessage(message, isError = false) {
    messageBox.textContent = message;
    messageBox.className = isError ? "message error" : "message";
}

function formatLabel(value) {
    if (value === null || value === undefined) {
        return "-";
    }

    const text = String(value).replace(/_/g, " ").trim();
    if (text.length === 0) {
        return "-";
    }

    return text.charAt(0) + text.slice(1).toLowerCase();
}

function escapeHtml(value) {
    const div = document.createElement("div");
    div.textContent = value;
    return div.innerHTML;
}

function createSummaryItem(text) {
    const box = document.createElement("div");
    box.className = "summary-item";
    box.innerHTML = `<span>${escapeHtml(text)}</span>`;
    return box;
}
