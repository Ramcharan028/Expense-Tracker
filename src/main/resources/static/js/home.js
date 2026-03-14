const apiBaseUrl = "/transactions";
const dashboardUrl = "/dashboard";

const monthlyIncomeForm = document.getElementById("monthlyIncomeForm");
const incomeMonthInput = document.getElementById("incomeMonth");
const monthlyIncomeInput = document.getElementById("monthlyIncome");
const goToDashboardBtn = document.getElementById("goToDashboardBtn");
const homeMessageBox = document.getElementById("homeMessageBox");

let existingMonthlyIncomeTransactionId = null;

incomeMonthInput.value = new Date().toISOString().slice(0, 7);

monthlyIncomeForm.addEventListener("submit", saveMonthlyIncome);
incomeMonthInput.addEventListener("change", loadExistingMonthlyIncome);
goToDashboardBtn.addEventListener("click", () => {
    window.location.href = dashboardUrl;
});

loadExistingMonthlyIncome();

async function loadExistingMonthlyIncome() {
    existingMonthlyIncomeTransactionId = null;
    homeMessageBox.textContent = "";

    try {
        const transactions = await fetchJson(apiBaseUrl);
        const selectedMonth = incomeMonthInput.value;

        const match = transactions.find((transaction) =>
            transaction.type === "INCOME" &&
            transaction.title === "Monthly Income" &&
            typeof transaction.date === "string" &&
            transaction.date.startsWith(selectedMonth)
        );

        if (match) {
            existingMonthlyIncomeTransactionId = match.id;
            monthlyIncomeInput.value = match.amount;
            showHomeMessage("Monthly income loaded. Update it if needed, then continue.");
        } else {
            monthlyIncomeInput.value = "";
            showHomeMessage("No monthly income saved for this month yet.");
        }
    } catch (error) {
        showHomeMessage("Unable to load saved monthly income right now.", true);
    }
}

async function saveMonthlyIncome(event) {
    event.preventDefault();

    const selectedMonth = incomeMonthInput.value;
    const amount = Number(monthlyIncomeInput.value);

    if (!selectedMonth) {
        showHomeMessage("Please select a month.", true);
        return;
    }

    if (!Number.isFinite(amount) || amount <= 0) {
        showHomeMessage("Please enter a valid monthly income amount.", true);
        return;
    }

    const payload = {
        title: "Monthly Income",
        category: "OTHERS",
        type: "INCOME",
        amount,
        date: `${selectedMonth}-01`,
        description: `Monthly income for ${selectedMonth}`
    };

    const isUpdate = existingMonthlyIncomeTransactionId !== null;
    const url = isUpdate ? `${apiBaseUrl}/${existingMonthlyIncomeTransactionId}` : apiBaseUrl;
    const method = isUpdate ? "PUT" : "POST";

    try {
        const response = await fetch(url, {
            method,
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify(payload)
        });

        if (!response.ok) {
            throw new Error("Unable to save monthly income.");
        }

        showHomeMessage("Monthly income saved. Redirecting to dashboard...");
        window.setTimeout(() => {
            window.location.href = dashboardUrl;
        }, 400);
    } catch (error) {
        showHomeMessage(error.message, true);
    }
}

async function fetchJson(url) {
    const response = await fetch(url);
    if (!response.ok) {
        throw new Error("Request failed");
    }
    return response.json();
}

function showHomeMessage(message, isError = false) {
    homeMessageBox.textContent = message;
    homeMessageBox.className = isError ? "message error" : "message";
}
