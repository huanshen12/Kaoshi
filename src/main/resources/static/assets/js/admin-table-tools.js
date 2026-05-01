(function (window, document) {
  function normalize(text) {
    return (text || "").toString().trim().toLowerCase();
  }

  function csvEscape(value) {
    const str = (value == null ? "" : String(value)).replace(/\r?\n|\r/g, " ").trim();
    if (/[",]/.test(str)) {
      return '"' + str.replace(/"/g, '""') + '"';
    }
    return str;
  }

  function exportCsv(table, rows, filename) {
    if (!table) return;
    const headers = Array.from(table.querySelectorAll("thead th")).map(function (th) {
      return csvEscape(th.textContent);
    });

    const lines = [headers.join(",")];
    rows.forEach(function (row) {
      const cells = Array.from(row.querySelectorAll("td")).map(function (td) {
        return csvEscape(td.textContent);
      });
      lines.push(cells.join(","));
    });

    const blob = new Blob(["\uFEFF" + lines.join("\n")], { type: "text/csv;charset=utf-8;" });
    const link = document.createElement("a");
    const url = URL.createObjectURL(blob);
    link.href = url;
    link.download = filename || "export.csv";
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
    URL.revokeObjectURL(url);
  }

  function bindTable(options) {
    const table = document.querySelector(options.tableSelector);
    if (!table) return;

    const tbody = table.querySelector("tbody");
    if (!tbody) return;

    const searchInput = document.querySelector(options.searchInputSelector);
    const pageSizeSelect = document.querySelector(options.pageSizeSelector);
    const pager = document.querySelector(options.pagerSelector);
    const exportBtn = document.querySelector(options.exportBtnSelector);

    const allRows = Array.from(tbody.querySelectorAll("tr"));
    const state = {
      query: "",
      page: 1,
      pageSize: Number((pageSizeSelect && pageSizeSelect.value) || options.defaultPageSize || 10)
    };

    function applyFilter() {
      const q = normalize(state.query);
      return allRows.filter(function (row) {
        if (!q) return true;
        return normalize(row.textContent).indexOf(q) > -1;
      });
    }

    function renderPager(total, pages) {
      if (!pager) return;
      if (pages <= 1) {
        pager.innerHTML = '<small class="text-muted">共 ' + total + ' 条</small>';
        return;
      }

      pager.innerHTML = [
        '<div class="d-flex align-items-center" style="gap:8px;">',
        '  <button type="button" class="btn btn-sm btn-outline-secondary" data-role="prev">上一页</button>',
        '  <small class="text-muted">第 ' + state.page + ' / ' + pages + ' 页，共 ' + total + ' 条</small>',
        '  <button type="button" class="btn btn-sm btn-outline-secondary" data-role="next">下一页</button>',
        '</div>'
      ].join("");

      const prev = pager.querySelector('[data-role="prev"]');
      const next = pager.querySelector('[data-role="next"]');
      if (prev) prev.disabled = state.page <= 1;
      if (next) next.disabled = state.page >= pages;

      if (prev) {
        prev.addEventListener("click", function () {
          if (state.page > 1) {
            state.page -= 1;
            render();
          }
        });
      }
      if (next) {
        next.addEventListener("click", function () {
          if (state.page < pages) {
            state.page += 1;
            render();
          }
        });
      }
    }

    function render() {
      const filtered = applyFilter();
      const total = filtered.length;
      const pages = Math.max(1, Math.ceil(total / state.pageSize));
      if (state.page > pages) state.page = pages;

      const start = (state.page - 1) * state.pageSize;
      const end = start + state.pageSize;

      allRows.forEach(function (row) {
        row.style.display = "none";
      });
      filtered.slice(start, end).forEach(function (row) {
        row.style.display = "";
      });

      renderPager(total, pages);
    }

    if (searchInput) {
      searchInput.addEventListener("input", function () {
        state.query = searchInput.value || "";
        state.page = 1;
        render();
      });
    }

    if (pageSizeSelect) {
      pageSizeSelect.addEventListener("change", function () {
        state.pageSize = Number(pageSizeSelect.value || 10);
        state.page = 1;
        render();
      });
    }

    if (exportBtn) {
      exportBtn.addEventListener("click", function () {
        const filtered = applyFilter();
        exportCsv(table, filtered, options.exportFileName || "export.csv");
      });
    }

    render();
  }

  window.AdminTableTools = {
    bindTable: bindTable,
    exportCsv: exportCsv
  };
})(window, document);
