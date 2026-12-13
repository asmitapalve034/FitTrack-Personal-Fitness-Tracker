(() => {
  const CAL_CIRC = 2 * Math.PI * 72; // 452.39
  const MIN_CIRC = 2 * Math.PI * 50; // 314.16

  let appState = null;
  let activeFilter = "All";
  let pendingDeleteId = null;
  let toastTimer = null;

  const $ = (id) => document.getElementById(id);

  function escapeHtml(text) {
    return String(text)
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;")
      .replace(/'/g, "&#39;");
  }

  function todayIso() {
    const d = new Date();
    const off = d.getTimezoneOffset();
    const local = new Date(d.getTime() - off * 60000);
    return local.toISOString().slice(0, 10);
  }

  function formatDate(iso) {
    const parts = iso.split("-");
    if (parts.length !== 3) return iso;
    const d = new Date(Number(parts[0]), Number(parts[1]) - 1, Number(parts[2]));
    return d.toLocaleDateString(undefined, { month: "short", day: "numeric", year: "numeric" });
  }

  function greetingPrefix() {
    const hr = new Date().getHours();
    if (hr < 12) return "Good Morning";
    if (hr < 17) return "Good Afternoon";
    return "Good Evening";
  }

  function showToast(msg) {
    const el = $("toast");
    el.textContent = msg;
    el.classList.remove("hidden");
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => el.classList.add("hidden"), 2600);
  }

  async function api(url, options = {}) {
    const res = await fetch(url, {
      headers: { "Content-Type": "application/json" },
      ...options,
    });
    const data = await res.json().catch(() => ({}));
    if (!res.ok) {
      throw new Error(data.error || "Request failed.");
    }
    return data;
  }

  function switchTab(tabName) {
    document.querySelectorAll(".seg-btn").forEach((btn) => {
      const isMatch = btn.dataset.tab === tabName;
      btn.classList.toggle("active", isMatch);
      btn.setAttribute("aria-selected", String(isMatch));
    });
    document.querySelectorAll(".tab-panel").forEach((panel) => {
      panel.classList.toggle("active", panel.id === `tab-${tabName}`);
    });
  }

  function applyTheme(theme) {
    document.documentElement.setAttribute("data-theme", theme);
    $("themeIconSun").classList.toggle("hidden", theme === "dark");
    $("themeIconMoon").classList.toggle("hidden", theme === "light");
    localStorage.setItem("fittrack-theme", theme);
  }

  function initTheme() {
    const saved = localStorage.getItem("fittrack-theme");
    const preferred = window.matchMedia && window.matchMedia("(prefers-color-scheme: dark)").matches
      ? "dark"
      : "light";
    applyTheme(saved || preferred);
  }

  function currentWeight() {
    if (appState && appState.profile) return appState.profile.weightKg;
    return appState ? appState.defaultWeightKg : 60;
  }

  function bmiPillClass(category) {
    if (category === "Normal") return "normal";
    if (category === "Underweight") return "under";
    if (category === "Overweight") return "over";
    if (category === "Obese") return "obese";
    return "neutral";
  }

  function renderAll() {
    if (!appState) return;
    const { profile, summary, workouts, storageMode } = appState;

    $("storageBadge").textContent = storageMode;
    $("profileBanner").classList.toggle("hidden", profile !== null);

    // Greeting
    $("greetingTitle").textContent = profile
      ? `${greetingPrefix()}, ${profile.name}`
      : "Welcome to FitTrack";

    // Activity Rings
    const calPct = Number(summary.caloriesProgress) || 0;
    const minPct = Number(summary.minutesProgress) || 0;
    const calRatio = Math.min(calPct / 100, 1);
    const minRatio = Math.min(minPct / 100, 1);

    $("calRing").style.strokeDashoffset = String(CAL_CIRC * (1 - calRatio));
    $("minRing").style.strokeDashoffset = String(MIN_CIRC * (1 - minRatio));
    $("avgGoalPct").textContent = `${Math.round((calPct + minPct) / 2)}%`;

    $("weeklyCalVal").textContent = summary.weeklyCalories;
    $("weeklyCalTarget").textContent = summary.caloriesTarget;
    $("calPctBadge").textContent = `${Math.round(calPct)}%`;
    $("calProgressBar").style.width = `${Math.min(calPct, 100)}%`;

    $("weeklyMinVal").textContent = summary.weeklyMinutes;
    $("weeklyMinTarget").textContent = summary.minutesTarget;
    $("minPctBadge").textContent = `${Math.round(minPct)}%`;
    $("minProgressBar").style.width = `${Math.min(minPct, 100)}%`;

    // BMI Card
    if (profile) {
      $("bmiValue").textContent = profile.bmi.toFixed(1);
      const badge = $("bmiBadge");
      badge.textContent = profile.bmiCategory;
      badge.className = `status-pill ${bmiPillClass(profile.bmiCategory)}`;
      $("bmiScaleNote").textContent = "WHO adult scale · updates workout calorie estimates";
      $("statHeight").textContent = `${profile.heightCm} cm`;
      $("statWeight").textContent = `${profile.weightKg} kg`;

      const clampedBmi = Math.max(15, Math.min(40, profile.bmi));
      const pinLeft = ((clampedBmi - 15) / (40 - 15)) * 100;
      const pin = $("bmiPin");
      pin.style.left = `${pinLeft}%`;
      pin.classList.remove("hidden");

      // Sync Profile form
      $("profName").value = profile.name;
      $("profHeight").value = profile.heightCm;
      $("profWeight").value = profile.weightKg;
      $("profMinutes").value = profile.weeklyMinutesTarget;
      $("profCalories").value = profile.weeklyCaloriesTarget;
    } else {
      $("bmiValue").textContent = "--";
      $("bmiBadge").textContent = "Not Set";
      $("bmiBadge").className = "status-pill neutral";
      $("bmiScaleNote").textContent = "Save your height & weight to calculate adult BMI.";
      $("statHeight").textContent = "-- cm";
      $("statWeight").textContent = `${appState.defaultWeightKg} kg (est.)`;
      $("bmiPin").classList.add("hidden");
    }
    updateProfilePreview();

    // All-time Mix
    const cardioMin = summary.minutesByType.Cardio || 0;
    const strengthMin = summary.minutesByType.Strength || 0;
    const totalMin = cardioMin + strengthMin;

    $("totalSessionsLabel").textContent = `${summary.totalWorkouts} session${summary.totalWorkouts === 1 ? "" : "s"}`;
    $("allTimeMinutesVal").textContent = summary.allTimeMinutes;
    $("cardioMinutesVal").textContent = `${cardioMin} min`;
    $("strengthMinutesVal").textContent = `${strengthMin} min`;

    if (totalMin === 0) {
      $("mixCardioBar").style.width = "50%";
      $("mixStrengthBar").style.width = "50%";
    } else {
      const cPct = (cardioMin / totalMin) * 100;
      $("mixCardioBar").style.width = `${cPct}%`;
      $("mixStrengthBar").style.width = `${100 - cPct}%`;
    }

    // Sorted newest first for presentation
    const sorted = [...workouts].sort((a, b) => {
      if (a.date !== b.date) return b.date.localeCompare(a.date);
      return b.id - a.id;
    });

    renderRecentWorkouts(sorted);
    renderWorkoutsTable(sorted);
  }

  function renderRecentWorkouts(sorted) {
    const list = $("recentWorkoutsList");
    if (sorted.length === 0) {
      list.innerHTML = `
        <div class="empty-state" style="padding: 24px 12px;">
          <p style="margin-bottom: 12px;">No workouts logged yet. Start by adding today's session.</p>
          <button type="button" class="btn btn-secondary" onclick="document.getElementById('quickAddBtn').click()">Log Workout</button>
        </div>`;
      return;
    }
    list.innerHTML = sorted.slice(0, 5).map((w) => {
      const cls = w.type.toLowerCase();
      const letter = w.type === "Cardio" ? "C" : "S";
      return `
        <div class="workout-item">
          <div class="workout-left">
            <span class="type-badge-icon ${cls}">${letter}</span>
            <div>
              <div class="workout-title">${escapeHtml(w.activity)}</div>
              <div class="workout-sub">${escapeHtml(w.type)} · ${formatDate(w.date)}</div>
            </div>
          </div>
          <div class="workout-right tabular">
            <strong>${w.minutes} min</strong>
            <span>${w.calories} kcal</span>
          </div>
        </div>`;
    }).join("");
  }

  function renderWorkoutsTable(sorted) {
    const q = $("searchInput").value.trim().toLowerCase();
    const filtered = sorted.filter((w) => {
      const matchesType = activeFilter === "All" || w.type === activeFilter;
      const matchesQuery = !q
        || w.activity.toLowerCase().includes(q)
        || w.date.toLowerCase().includes(q)
        || w.type.toLowerCase().includes(q);
      return matchesType && matchesQuery;
    });

    const hasAnyWorkouts = sorted.length > 0;
    const hasRows = filtered.length > 0;

    $("workoutsTableWrap").classList.toggle("hidden", !hasRows);
    $("workoutsEmpty").classList.toggle("hidden", hasRows);

    if (!hasRows) {
      const emptyEl = $("workoutsEmpty");
      if (hasAnyWorkouts) {
        emptyEl.querySelector("h3").textContent = "No matching workouts";
        emptyEl.querySelector("p").textContent = "Try clearing your search or switching the workout type filter.";
        $("emptyAddBtn").classList.add("hidden");
      } else {
        emptyEl.querySelector("h3").textContent = "No workouts recorded";
        emptyEl.querySelector("p").textContent = "Log your first cardio or strength session to see calories and weekly ring progress.";
        $("emptyAddBtn").classList.remove("hidden");
      }
      return;
    }

    $("workoutsTbody").innerHTML = filtered.map((w) => {
      const cls = w.type.toLowerCase();
      return `
        <tr>
          <td><strong>${escapeHtml(w.activity)}</strong></td>
          <td><span class="row-type-pill ${cls}">${escapeHtml(w.type)}</span></td>
          <td class="tabular">${formatDate(w.date)}</td>
          <td class="num tabular">${w.minutes} min</td>
          <td class="num tabular">${w.calories} kcal</td>
          <td class="actions-col">
            <div class="row-actions">
              <button type="button" class="row-btn" data-edit="${w.id}">Edit</button>
              <button type="button" class="row-btn danger" data-del="${w.id}">Delete</button>
            </div>
          </td>
        </tr>`;
    }).join("");
  }

  function getSelectedModalType() {
    const active = document.querySelector(".type-option.active");
    return active ? active.dataset.type : "Cardio";
  }

  function setSelectedModalType(type) {
    document.querySelectorAll(".type-option").forEach((btn) => {
      btn.classList.toggle("active", btn.dataset.type === type);
    });
    updateLiveCaloriePreview();
  }

  function updateLiveCaloriePreview() {
    const mins = Number($("wMinutes").value) || 0;
    const met = getSelectedModalType() === "Cardio" ? 7.0 : 5.0;
    const cal = mins > 0 ? Math.round(met * currentWeight() * (mins / 60)) : 0;
    $("liveCalPreview").textContent = `${cal} kcal`;
  }

  function openWorkoutModal(workout = null) {
    $("modalError").classList.add("hidden");
    if (workout) {
      $("modalTitle").textContent = "Edit Workout";
      $("saveWorkoutBtn").textContent = "Update Workout";
      $("workoutId").value = workout.id;
      setSelectedModalType(workout.type);
      $("wActivity").value = workout.activity;
      $("wDate").value = workout.date;
      $("wMinutes").value = workout.minutes;
    } else {
      $("modalTitle").textContent = "Log Workout";
      $("saveWorkoutBtn").textContent = "Save Workout";
      $("workoutId").value = "";
      setSelectedModalType("Cardio");
      $("wActivity").value = "";
      $("wDate").value = todayIso();
      $("wMinutes").value = "30";
    }
    updateLiveCaloriePreview();
    $("workoutModal").classList.remove("hidden");
    $("wActivity").focus();
  }

  function closeWorkoutModal() {
    $("workoutModal").classList.add("hidden");
  }

  function openConfirmDelete(workout) {
    pendingDeleteId = workout.id;
    $("confirmMessage").textContent = `Delete "${workout.activity}" (${workout.minutes} min on ${formatDate(workout.date)})?`;
    $("confirmModal").classList.remove("hidden");
  }

  function closeConfirmDelete() {
    pendingDeleteId = null;
    $("confirmModal").classList.add("hidden");
  }

  function updateProfilePreview() {
    const h = Number($("profHeight").value);
    const w = Number($("profWeight").value);
    const estWeight = w >= 20 && w <= 400 ? w : currentWeight();

    $("previewCardioCal").textContent = `${Math.round(7.0 * estWeight * 0.5)} kcal`;
    $("previewStrengthCal").textContent = `${Math.round(5.0 * estWeight * 0.5)} kcal`;

    if (h >= 50 && h <= 272 && w >= 20 && w <= 400) {
      const m = h / 100;
      const bmi = w / (m * m);
      let cat = "Obese";
      if (bmi < 18.5) cat = "Underweight";
      else if (bmi < 25) cat = "Normal";
      else if (bmi < 30) cat = "Overweight";

      $("previewBmiVal").textContent = bmi.toFixed(1);
      const badge = $("previewBmiBadge");
      badge.textContent = cat;
      badge.className = `status-pill ${bmiPillClass(cat)}`;
    } else {
      $("previewBmiVal").textContent = "--";
      $("previewBmiBadge").textContent = "Enter Metrics";
      $("previewBmiBadge").className = "status-pill neutral";
    }
  }

  async function refreshState() {
    appState = await api("/api/state");
    renderAll();
  }

  function bindEvents() {
    // Tabs
    document.querySelectorAll(".seg-btn").forEach((btn) => {
      btn.addEventListener("click", () => switchTab(btn.dataset.tab));
    });

    $("bannerSetupBtn").addEventListener("click", () => switchTab("profile"));
    $("editProfileShortcut").addEventListener("click", () => switchTab("profile"));
    $("seeAllWorkoutsBtn").addEventListener("click", () => switchTab("workouts"));

    // Theme
    $("themeToggle").addEventListener("click", () => {
      const current = document.documentElement.getAttribute("data-theme");
      applyTheme(current === "dark" ? "light" : "dark");
    });

    // Add workout triggers
    [$("quickAddBtn"), $("addWorkoutBtn"), $("emptyAddBtn")].forEach((btn) => {
      btn.addEventListener("click", () => openWorkoutModal(null));
    });

    // Export CSV
    [$("exportBtn"), $("exportOverviewBtn")].forEach((btn) => {
      btn.addEventListener("click", () => {
        window.location.href = "/api/export";
        showToast("Downloading CSV report...");
      });
    });

    // Search & filter
    $("searchInput").addEventListener("input", () => renderAll());
    document.querySelectorAll(".filter-pill").forEach((pill) => {
      pill.addEventListener("click", () => {
        activeFilter = pill.dataset.filter;
        document.querySelectorAll(".filter-pill").forEach((p) => p.classList.remove("active"));
        pill.classList.add("active");
        renderAll();
      });
    });

    // Table Edit / Delete delegation
    $("workoutsTbody").addEventListener("click", (e) => {
      const editBtn = e.target.closest("[data-edit]");
      if (editBtn) {
        const id = Number(editBtn.dataset.edit);
        const found = appState.workouts.find((w) => w.id === id);
        if (found) openWorkoutModal(found);
        return;
      }
      const delBtn = e.target.closest("[data-del]");
      if (delBtn) {
        const id = Number(delBtn.dataset.del);
        const found = appState.workouts.find((w) => w.id === id);
        if (found) openConfirmDelete(found);
      }
    });

    // Workout Modal controls
    $("closeModalBtn").addEventListener("click", closeWorkoutModal);
    $("cancelModalBtn").addEventListener("click", closeWorkoutModal);
    $("workoutModal").addEventListener("click", (e) => {
      if (e.target === $("workoutModal")) closeWorkoutModal();
    });

    document.querySelectorAll(".type-option").forEach((btn) => {
      btn.addEventListener("click", () => setSelectedModalType(btn.dataset.type));
    });

    document.querySelectorAll(".chip[data-activity]").forEach((chip) => {
      chip.addEventListener("click", () => {
        $("wActivity").value = chip.dataset.activity;
        if (chip.dataset.type) setSelectedModalType(chip.dataset.type);
      });
    });

    document.querySelectorAll(".chip[data-mins]").forEach((chip) => {
      chip.addEventListener("click", () => {
        $("wMinutes").value = chip.dataset.mins;
        updateLiveCaloriePreview();
      });
    });

    $("wMinutes").addEventListener("input", updateLiveCaloriePreview);

    $("workoutForm").addEventListener("submit", async (e) => {
      e.preventDefault();
      const errEl = $("modalError");
      errEl.classList.add("hidden");

      const id = $("workoutId").value;
      const payload = {
        type: getSelectedModalType(),
        date: $("wDate").value,
        activity: $("wActivity").value,
        minutes: Number($("wMinutes").value),
      };

      try {
        if (id) {
          await api(`/api/workouts/${id}`, { method: "PUT", body: JSON.stringify(payload) });
          showToast("Workout updated");
        } else {
          await api("/api/workouts", { method: "POST", body: JSON.stringify(payload) });
          showToast("Workout logged");
        }
        closeWorkoutModal();
        await refreshState();
      } catch (err) {
        errEl.textContent = err.message;
        errEl.classList.remove("hidden");
      }
    });

    // Delete Confirm Modal
    $("confirmCancelBtn").addEventListener("click", closeConfirmDelete);
    $("confirmModal").addEventListener("click", (e) => {
      if (e.target === $("confirmModal")) closeConfirmDelete();
    });
    $("confirmDeleteBtn").addEventListener("click", async () => {
      if (pendingDeleteId == null) return;
      try {
        await api(`/api/workouts/${pendingDeleteId}`, { method: "DELETE" });
        closeConfirmDelete();
        showToast("Workout deleted");
        await refreshState();
      } catch (err) {
        closeConfirmDelete();
        showToast(err.message);
      }
    });

    // Profile Form
    ["profHeight", "profWeight"].forEach((id) => {
      $(id).addEventListener("input", updateProfilePreview);
    });

    $("profileForm").addEventListener("submit", async (e) => {
      e.preventDefault();
      const errEl = $("profileError");
      errEl.classList.add("hidden");

      const payload = {
        name: $("profName").value,
        heightCm: Number($("profHeight").value),
        weightKg: Number($("profWeight").value),
        weeklyMinutesTarget: Number($("profMinutes").value),
        weeklyCaloriesTarget: Number($("profCalories").value),
      };

      try {
        await api("/api/profile", { method: "PUT", body: JSON.stringify(payload) });
        showToast("Profile & BMI saved");
        await refreshState();
      } catch (err) {
        errEl.textContent = err.message;
        errEl.classList.remove("hidden");
      }
    });

    // Escape closes modals
    document.addEventListener("keydown", (e) => {
      if (e.key === "Escape") {
        closeWorkoutModal();
        closeConfirmDelete();
      }
    });
  }

  async function init() {
    initTheme();
    bindEvents();
    try {
      await refreshState();
    } catch (err) {
      showToast(err.message || "Unable to connect to FitTrack server.");
    }
  }

  init();
})();
