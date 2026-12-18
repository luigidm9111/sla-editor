/* Controllers for the 10 views. All server traffic goes through Api (js/api.js). */
(function () {
  'use strict';

  var app = angular.module('slaEditor');

  /* ---------- helpers ---------- */
  app.factory('Util', ['$q', function ($q) {
    return {
      // run fn(item) one after the other
      seq: function (items, fn) {
        return items.reduce(function (p, it) { return p.then(function () { return fn(it); }); }, $q.when());
      },
      // tolerant field readers: the REST payload names come from the thesis data model (App. C3)
      comp: function (c) {
        return { id: c.id !== undefined ? c.id : (c.idcomponents !== undefined ? c.idcomponents : c.idComponents),
                 name: c.name, type: c.type || c.componentcat || c.category,
                 description: c.description || c.descr || '' };
      },
      threat: function (t) {
        function neutral(r) { return /NON TROVATO/i.test(r) ? 'n/a' : r; }  // UI only: data untouched
        var st = t.stride;
        if (angular.isArray(st)) { st = st.filter(function (s) { return s && angular.isString(s); })[0] || ''; }
        return { id: t.idThreat !== undefined ? t.idThreat : t.idthreats, name: t.name || t.threatname,
                 desc: t.descr || t.threatdescription || t.description, reason: neutral(t.Question || t.question || ''),
                 source: t.Source || t.source || '', stride: (st || '').toUpperCase(), show: t.show };
      },
      safeName: function (s) { return String(s).replace(/[^A-Za-z0-9_.-]+/g, '_'); },
      errText: function (rej) {
        if (rej && rej.status > 0 && rej.status < 500) { return 'Request failed (' + rej.status + ').'; }
        return null;       // 0/5xx already shown by the global banner
      }
    };
  }]);

  /* require registered user for every wizard step except Start */
  function needUser($location, Store) {
    if (!Store.state.user) { $location.path('/start'); return false; }
    return true;
  }

  /* ---------- AI Threat Modeling Assistant (update 2026) ---------- */
  app.controller('AssistantCtrl', ['$scope', '$location', '$timeout', 'Api', 'Store', function ($scope, $location, $timeout, Api, Store) {
    $scope.user = Store.state.user;
    $scope.status = null;
    $scope.catalog = null;
    $scope.msgs = [];
    $scope.input = '';
    $scope.busy = false;
    $scope.quick = [
      'Proponi i threat STRIDE per i miei componenti',
      'Quali rischi AI/LLM 2026 devo considerare?',
      'Suggerisci controlli NIST SP 800-53 r5 per i threat piu\' critici',
      'Suggest STRIDE threats for my components'
    ];
    Api.assistantStatus().then(function (s) { $scope.status = s; });
    Api.assistantCatalog().then(function (c) { $scope.catalog = c; });

    function scroll() { $timeout(function () { var b = document.getElementById('chatBox'); if (b) { b.scrollTop = b.scrollHeight; } }, 0); }

    $scope.send = function (text) {
      var t = (text || $scope.input || '').trim();
      if (!t || $scope.busy || !$scope.user) { return; }
      var hist = $scope.msgs.filter(function (m) { return !m.err; }).map(function (m) { return { role: m.role, content: m.text }; });
      $scope.msgs.push({ role: 'user', text: t });
      $scope.input = '';
      $scope.busy = true;
      scroll();
      Api.assistantChat($scope.user.id, t, hist).then(function (r) {
        $scope.msgs.push({ role: 'assistant', text: r.reply, suggestions: r.suggestions || [], notConfigured: !r.configured, applied: {} });
      }, function (rej) {
        $scope.msgs.push({ role: 'assistant', err: true, text: 'Request failed' + (rej && rej.status > 0 ? ' (' + rej.status + ')' : '') + '.' });
      }).finally(function () { $scope.busy = false; scroll(); });
    };

    // Explicit user action: marks the proposed threats in the wizard selection. Nothing is saved until the user saves in "Threat Modeling".
    $scope.apply = function (m, s) {
      var sel = Store.state.threats[s.componentId] = Store.state.threats[s.componentId] || {};
      s.threats.forEach(function (t) { sel[t.id] = true; });
      Store.state.saved.threats = false;
      Store.save();
      m.applied[s.componentId] = true;
    };
    $scope.goThreats = function () { $location.path('/threats'); };
    $scope.anyApplied = function () { return $scope.msgs.some(function (m) { return m.applied && Object.keys(m.applied).length; }); };
  }]);

  /* ---------- 0. Welcome / UML ---------- */
  app.controller('WelcomeCtrl', ['$scope', function ($scope) { }]);

  app.controller('UmlCtrl', ['$scope', function ($scope) {
    $scope.diagrams = [
      { name: 'Activity Diagram',  src: 'img/uml/activity.png' },
      { name: 'Use Case Diagram',  src: 'img/uml/usecase.png' },
      { name: 'ER Diagram (Database)', src: 'img/uml/er.png' },
      { name: 'Class Diagram',     src: 'img/uml/class.png' },
      { name: 'Deployment Diagram', src: 'img/uml/deployment.png' },
      { name: 'Domain Diagram',    src: 'img/uml/domain.png' }
    ];
    $scope.big = null;
  }]);

  /* ---------- 1. Start ---------- */
  app.controller('StartCtrl', ['$scope', '$location', 'Api', 'Store', function ($scope, $location, Api, Store) {
    var u = Store.state.user;
    $scope.form = { name: u ? u.name : '', surname: u ? u.surname : '' };
    $scope.saved = !!u;
    $scope.busy = false;
    $scope.submitted = false;
    $scope.save = function () {
      $scope.submitted = true;
      if ($scope.f.$invalid) { return; }
      $scope.busy = true;
      var n = $scope.form.name.trim(), s = $scope.form.surname.trim();
      Api.registerUser(n, s).then(function (id) {
        if (!Store.state.user || Store.state.user.id !== id) { Store.reset(); }
        Store.state.user = { id: id, name: n, surname: s };
        Store.save();
        $scope.saved = true;
      }).finally(function () { $scope.busy = false; });
    };
    $scope.next = function () { $location.path('/system'); };
  }]);

  /* ---------- 2. Insert System Detail ---------- */
  app.controller('SystemCtrl', ['$scope', '$location', '$q', 'Api', 'Store', 'Data', 'Util',
  function ($scope, $location, $q, Api, Store, Data, Util) {
    if (!needUser($location, Store)) { return; }
    var uid = Store.state.user.id;
    $scope.questions = Data.questionnaire;
    $scope.yn = [{ v: true, l: 'Yes' }, { v: false, l: 'No' }];
    $scope.categories = [];
    $scope.components = [];
    $scope.form = { name: '', type: '', description: '' };
    $scope.submitted = false;
    $scope.modal = { open: false, comp: null, answers: [] };
    $scope.loading = true;
    $scope.schemeUrl = null;
    $scope.schemeOk = false;

    function reload() {
      return Api.getComponents(uid).then(function (list) {
        $scope.components = (list || []).map(Util.comp);
      });
    }
    Api.getCategories().then(function (c) { $scope.categories = c; });
    reload().finally(function () { $scope.loading = false; });
    $scope.refreshScheme = function () { $scope.schemeUrl = Api.schemeUrl(uid); $scope.schemeOk = true; };
    $scope.refreshScheme();

    $scope.duplicate = function () {
      var n = ($scope.form.name || '').trim().toLowerCase();
      return $scope.components.some(function (c) { return (c.name || '').toLowerCase() === n; });
    };
    $scope.add = function () {
      $scope.submitted = true;
      if (!$scope.form.name.trim() || !$scope.form.type || $scope.duplicate()) { return; }
      $scope.modal = { open: true, comp: null, answers: Data.questionnaire.map(function () { return true; }) };
      document.body.classList.add('modal-open');
    };
    $scope.properties = function (c) {
      var a = Store.state.answers[c.id] || Data.questionnaire.map(function () { return true; });
      $scope.modal = { open: true, comp: c, answers: a.slice() };
      document.body.classList.add('modal-open');
    };
    $scope.close = function () {
      var m = $scope.modal;
      var done = function () { m.open = false; document.body.classList.remove('modal-open'); };
      if (m.comp) {                      // editing: keep answers only
        Store.state.answers[m.comp.id] = m.answers.slice(); Store.state.saved.threats = false; Store.save(); done(); return;
      }
      var f = $scope.form, answers = m.answers.slice();
      Api.addComponent(f.name.trim(), f.description.trim() || ' ', uid, f.type).then(reload).then(function () {
        var created = $scope.components.filter(function (c) { return c.name === f.name.trim(); }).pop();
        if (created) { Store.state.answers[created.id] = answers; Store.save(); }
        $scope.form = { name: '', type: '', description: '' };
        $scope.submitted = false;
        done();
      });
    };
    $scope.remove = function (c) {
      if (!window.confirm('Delete component "' + c.name + '"?')) { return; }
      Api.deleteComponent(c.id).then(reload).then(function () {
        delete Store.state.answers[c.id]; delete Store.state.threats[c.id]; delete Store.state.risk[c.id];
        delete Store.state.controls[c.id]; Store.save();
      });
    };
    $scope.upload = function () {
      var f = document.getElementById('schemeFile').files[0];
      $scope.upErr = null;
      if (!f) { $scope.upErr = 'Select a .jpg or .png file first.'; return; }
      if (!/^image\/(jpeg|png)$/.test(f.type)) { $scope.upErr = 'Only .jpg and .png images are accepted.'; return; }
      Api.uploadScheme(uid, f).then(function () { $scope.refreshScheme(); });
    };
    $scope.next = function () { $location.path('/threats'); };
  }]);

  /* ---------- 3. Threat Modeling ---------- */
  app.controller('ThreatsCtrl', ['$scope', '$location', '$q', 'Api', 'Store', 'Data', 'Util',
  function ($scope, $location, $q, Api, Store, Data, Util) {
    if (!needUser($location, Store)) { return; }
    var uid = Store.state.user.id;
    $scope.loading = true;
    $scope.comps = [];
    $scope.schemeUrl = Api.schemeUrl(uid);
    $scope.saved = !!Store.state.saved.threats;
    $scope.sel = { c: null };

    function excludedByAnswers(compId, t) {
      var ans = Store.state.answers[compId];
      if (!ans) { return false; }
      return Data.questionnaire.some(function (q, i) { return ans[i] === false && q.threats.indexOf(t.name) >= 0; });
    }

    Api.getComponents(uid).then(function (list) {
      var comps = list.map(Util.comp), types = {};
      comps.forEach(function (c) { types[c.type] = true; });
      return $q.all(Object.keys(types).map(function (ty) {
        return Api.getThreatsByCategory(ty).then(function (r) { types[ty] = (r || []).map(Util.threat); });
      })).then(function () {
        comps.forEach(function (c) {
          c.threats = (types[c.type] || []).filter(function (t) { return !excludedByAnswers(c.id, t); });
          var sel = Store.state.threats[c.id] = Store.state.threats[c.id] || {};
          // drop selections that are no longer applicable (answer changed to "No")
          Object.keys(sel).forEach(function (k) { if (!c.threats.some(function (t) { return String(t.id) === k; })) { delete sel[k]; } });
        });
        $scope.comps = comps;
        $scope.sel.c = comps[0] || null;
      });
    }).finally(function () { $scope.loading = false; });

    $scope.toggleAll = function () {
      var all = $scope.comps.every(function (c) { return c.threats.every(function (t) { return Store.state.threats[c.id][t.id]; }); });
      $scope.comps.forEach(function (c) {
        c.threats.forEach(function (t) { if (all) { delete Store.state.threats[c.id][t.id]; } else { Store.state.threats[c.id][t.id] = true; } });
      });
      $scope.saved = false;
    };
    $scope.changed = function () { $scope.saved = false; };
    $scope.save = function () {
      Util.seq($scope.comps, function (c) {
        var info = Store.state.threatInfo[c.id] = {};
        return Api.clearThreatAssoc(c.id).then(function () {
          var picked = c.threats.filter(function (t) { return Store.state.threats[c.id][t.id]; });
          picked.forEach(function (t) { info[t.id] = { name: t.name, stride: t.stride, source: t.source, desc: t.desc }; });
          return Util.seq(picked, function (t) { return Api.addThreatAssoc(c.id, t.id); });
        });
      }).then(function () {
        Store.state.saved.threats = true; Store.state.saved.risk = false; Store.save(); $scope.saved = true;
      });
    };
    $scope.next = function () { $location.path('/ranking'); };
  }]);

  /* ---------- 4. Ranking ---------- */
  app.controller('RankingCtrl', ['$scope', '$location', '$q', 'Api', 'Store', 'Data', 'Risk', 'Util',
  function ($scope, $location, $q, Api, Store, Data, Risk, Util) {
    if (!needUser($location, Store)) { return; }
    var uid = Store.state.user.id;
    $scope.Data = Data;
    $scope.mode = Store.state.riskMode;
    $scope.legend = Data.levels;
    $scope.saved = !!Store.state.saved.risk;
    $scope.comps = [];
    $scope.tip = null;

    function buildBlocks() {
      var out = [];
      Api.getComponents(uid).then(function (list) {
        list.map(Util.comp).forEach(function (c) {
          var info = Store.state.threatInfo[c.id] || {}, blocks = [];
          var store = Store.state.risk[c.id] = Store.state.risk[c.id] || {};
          if ($scope.mode === 'stride') {
            Data.stride.forEach(function (s) {
              var n = Object.keys(info).filter(function (k) { return info[k].stride === s; }).length;
              if (n) { blocks.push({ key: s, label: s, short: s, n: n }); }
            });
          } else {
            Object.keys(info).forEach(function (k) {
              blocks.push({ key: 't' + k, label: info[k].name + ' (' + info[k].stride + ')', short: info[k].name, n: 1 });
            });
          }
          blocks.forEach(function (b) {
            b.values = (store[b.key] && store[b.key].values) || Risk.zeros();
            b.open = [true, false, false, false];
            b.res = Risk.compute(b.values);
          });
          c.blocks = blocks;
          out.push(c);
        });
        $scope.comps = out;
      });
    }
    buildBlocks();

    $scope.recalc = function (b) {
      b.values = b.values.map(function (v) { v = Number(v); return (isNaN(v) || v < 0) ? 0 : (v > 9 ? 9 : v); });
      b.res = Risk.compute(b.values);
      $scope.saved = false;
    };
    $scope.fmt = Risk.fmt;
    $scope.first = function (w) { return w.charAt(0); };
    $scope.setMode = function (m) {
      if ($scope.mode === m) { return; }
      $scope.mode = m; Store.state.riskMode = m; Store.state.saved.risk = false; $scope.saved = false; Store.save();
      buildBlocks();
    };
    $scope.showTip = function (b, i, ev) {
      if (ev) { ev.stopPropagation(); }
      $scope.tip = { b: b, i: i };
    };
    $scope.hideTip = function () { $scope.tip = null; };
    $scope.isTip = function (b, i) { return $scope.tip && $scope.tip.b === b && $scope.tip.i === i; };
    $scope.save = function () {
      $scope.comps.forEach(function (c) {
        var r = Store.state.risk[c.id] = {};
        c.blocks.forEach(function (b) { r[b.key] = { values: b.values.slice(), level: b.res.level, index: b.res.index }; });
      });
      var names = Risk.factors;
      var mode = $scope.mode === 'stride' ? 'STRIDE' : 'THREAT';
      Util.seq($scope.comps, function (c) {
        var items = c.blocks.filter(function (b) { return b.n > 0 || mode === 'THREAT'; }).map(function (b) {
          var f = {}; names.forEach(function (nm, i) { f[nm] = Number(b.values[i]) || 0; });
          return { key: mode === 'THREAT' ? String(b.key).replace(/^t/, '') : b.key, factors: f };
        });
        return Api.saveRisk(c.id, mode, items);   // sequential: parallel PUTs deadlock on InnoDB gap locks
      }).then(function () {
        Store.state.saved.risk = true; Store.state.saved.controls = false; Store.save(); $scope.saved = true;
      }, function (e) { $scope.error = 'Save failed: ' + ((e && e.data && e.data.message) || (e && e.status) || 'error'); });
    };
    $scope.reset = function () {
      $scope.comps.forEach(function (c) { c.blocks.forEach(function (b) { b.values = Risk.zeros(); b.res = Risk.compute(b.values); }); });
      $scope.saved = false;
    };
    $scope.next = function () { $location.path('/controls'); };
  }]);

  /* ---------- 5. Select Security Controls ---------- */
  app.controller('ControlsCtrl', ['$scope', '$location', '$q', 'Api', 'Store', 'Data', 'Util',
  function ($scope, $location, $q, Api, Store, Data, Util) {
    if (!needUser($location, Store)) { return; }
    var uid = Store.state.user.id;
    $scope.Data = Data;
    $scope.comps = [];
    $scope.loading = true;
    $scope.saved = !!Store.state.saved.controls;
    $scope.helpOpen = false;
    $scope.results = [];

    // level index of a threat of a component, from the risk step (stride or per-threat approach)
    function threatLevel(compId, t) {
      var r = Store.state.risk[compId] || {};
      var b = r[t.stride] || r['t' + t.id];
      return b ? b.index : 0;
    }

    $q.all([Api.getComponents(uid), Api.getSuggestedControls(), Api.getControls()]).then(function (res) {
      var sugg = res[1] || [], all = res[2] || [];
      var comps = res[0].map(Util.comp);
      comps.forEach(function (c) {
        var info = Store.state.threatInfo[c.id] || {};
        var risk = Store.state.risk[c.id] || {};
        c.view = 'suggested'; c.onlyReq = false;
        c.threatList = Object.keys(info).map(function (k) {
          var t = { id: k, name: info[k].name, stride: info[k].stride, desc: info[k].desc };
          t.index = threatLevel(c.id, t); t.level = Data.levels[t.index];
          t.controls = sugg.filter(function (s) { return s.threatname === t.name; }).map(function (s) {
            return { id: s.control, name: s.controlname, desc: s.controldesc, minrisk: s.minrisk,
                     baseline: Data.baselineLabels[s.minrisk] || String(s.minrisk), required: s.minrisk <= t.index };
          });
          return t;
        });
        var strides = {};
        c.threatList.forEach(function (t) { strides[t.stride] = true; });
        c.categories = Data.stride.filter(function (s) { return strides[s]; }).map(function (s) {
          return { stride: s, controls: all.filter(function (k) { return (k.stride || '').toUpperCase() === s; }).map(function (k) {
            return { id: k.control, name: k.controlname, desc: k.controldesc, minrisk: k.minrisk,
                     baseline: Data.baselineLabels[k.minrisk] || String(k.minrisk) };
          }) };
        });
        c.sel = Store.state.controls[c.id] = Store.state.controls[c.id] || {};
        // result table row: highest level for each STRIDE category
        var row = {};
        c.threatList.forEach(function (t) { row[t.stride] = Math.max(row[t.stride] === undefined ? -1 : row[t.stride], t.index); });
        c.riskRow = row;
      });
      $scope.comps = comps;
      $scope.cols = comps;
    }).finally(function () { $scope.loading = false; });

    $scope.cellStyle = function (c, s) {
      var v = c.riskRow[s];
      return v === undefined ? {} : { 'background-color': Data.levelColor[Data.levels[v]] };
    };
    $scope.cellText = function (c, s) { var v = c.riskRow[s]; return v === undefined ? '' : Data.levels[v]; };
    $scope.visible = function (c, ctl) { return !c.onlyReq || ctl.required; };
    $scope.isSel = function (c, ctl) { return !!c.sel[ctl.id]; };
    $scope.toggleSel = function (c, ctl, stride) {
      if (c.sel[ctl.id]) { delete c.sel[ctl.id]; } else { c.sel[ctl.id] = { name: ctl.name, stride: stride }; }
      $scope.saved = false;
    };
    $scope.selectAll = function (c) {
      c.threatList.forEach(function (t) { t.controls.forEach(function (k) {
        if ($scope.visible(c, k)) { c.sel[k.id] = { name: k.name, stride: t.stride }; } }); });
      $scope.saved = false;
    };
    $scope.clearAll = function (c) { Object.keys(c.sel).forEach(function (k) { delete c.sel[k]; }); $scope.saved = false; };
    $scope.resetAll = function () { $scope.comps.forEach($scope.clearAll); };
    $scope.count = function (c) { return Object.keys(c.sel).length; };
    $scope.save = function () {
      Util.seq($scope.comps, function (c) {
        return Api.clearControlAssoc(c.id).then(function () {
          return Util.seq(Object.keys(c.sel), function (k) { return Api.addControlAssoc(k, c.id); });
        });
      }).then(function () {
        Store.state.saved.controls = true; Store.state.saved.metrics = false; Store.save(); $scope.saved = true;
      });
    };
    $scope.next = function () { $location.path('/metrics1'); };
  }]);

  /* ---------- 6 / 7. Security Metrics ---------- */
  function loadMetrics($scope, $q, Api, Store, Util, Data, filter, bucket, fetch) {
    var uid = Store.state.user.id;
    $scope.loading = true;
    $scope.Data = Data;
    return Api.getComponents(uid).then(function (list) {
      var comps = list.map(Util.comp);
      return $q.all(comps.map(function (c) {
        return (fetch || Api.getMetrics)(c.id).then(function (ms) {
          c.metrics = (ms || []).filter(filter).map(function (m) {
            return { id: m.id, name: m.metricname, desc: m.metricdescr, nist: m.nist, in1: m.input1, in2: m.input2,
                     op: m.op, unit: m.unit, min: m.min, max: m.max, threat: m.threatname, stride: (m.stride || '').toUpperCase(),
                     formula: m.formula, value: m.value, yesno: m.outputYES_NO, def: m.def };
          });
          var st = Store.state[bucket][c.id] = Store.state[bucket][c.id] || {};
          c.metrics.forEach(function (m) {
            st[m.id] = st[m.id] || { sel: false, v1: 0, v2: 0 };
            m.st = st[m.id];
          });
          c.controls = Object.keys(Store.state.controls[c.id] || {}).map(function (k) {
            return { id: k, name: Store.state.controls[c.id][k].name };
          });
        });
      })).then(function () { $scope.comps = comps; });
    }).finally(function () { $scope.loading = false; });
  }

  app.controller('Metrics1Ctrl', ['$scope', '$location', '$q', 'Api', 'Store', 'Data', 'Util',
  function ($scope, $location, $q, Api, Store, Data, Util) {
    if (!needUser($location, Store)) { return; }
    $scope.comps = [];
    $scope.showCtl = {};
    loadMetrics($scope, $q, Api, Store, Util, Data, function () { return true; }, 'metrics1');
    $scope.label = function (v, n) { return angular.isString(v) && !/^\d+$/.test(v) ? v : 'Input ' + n; };
    $scope.hasIn = function (v) { return v !== null && v !== undefined && v !== ''; };
    $scope.changed = function () { Store.save(); };
    $scope.next = function () { $location.path('/metrics2'); };
  }]);

  app.controller('Metrics2Ctrl', ['$scope', '$location', '$q', 'Api', 'Store', 'Data', 'Util',
  function ($scope, $location, $q, Api, Store, Data, Util) {
    if (!needUser($location, Store)) { return; }
    $scope.comps = [];
    loadMetrics($scope, $q, Api, Store, Util, Data, function (m) { return !!(m.threatname || m.stride); }, 'metrics2', Api.getMetricsThreat)
      .then(function () {
        $scope.comps.forEach(function (c) {
          c.cats = Data.stride.map(function (s) {
            return { stride: s, items: c.metrics.filter(function (m) { return m.stride === s; }) };
          });
        });
      });
    $scope.changed = function () { Store.save(); };
    $scope.build = function () {
      // persist the chosen metrics (controls-based from step 6 + threat-based from step 7) before the SLA is generated
      Util.seq($scope.comps, function (c) {
        return Api.getMetrics(c.id).then(function (valid1) {
          var items = [], seen = {};
          (valid1 || []).forEach(function (m) {
            var a = (Store.state.metrics1[c.id] || {})[m.id];
            if (a && a.sel && !seen[m.id]) { seen[m.id] = 1; items.push({ metricId: m.id, value: String(a.v1) }); }
          });
          c.metrics.forEach(function (m) {
            if (m.st.sel && !seen[m.id]) { seen[m.id] = 1; items.push({ metricId: m.id, value: String(m.st.v1) }); }
          });
          return Api.saveSelectedMetrics(c.id, items);
        });
      }).then(function () { Store.state.saved.sla = true; Store.save(); $location.path('/sla'); },
        function (e) { $scope.error = 'Save failed: ' + ((e && e.data && e.data.message) || (e && e.status) || 'error'); });
    };
  }]);

  /* ---------- 8. SLA Overview (XML built by the backend, GET /sla/{id}) ---------- */
  app.controller('SlaCtrl', ['$scope', '$location', '$q', '$window', 'Api', 'Store', 'Util',
  function ($scope, $location, $q, $window, Api, Store, Util) {
    if (!needUser($location, Store)) { return; }
    $scope.slas = [];
    $scope.loading = true;
    Api.getComponents(Store.state.user.id).then(function (list) {
      return $q.all(list.map(Util.comp).map(function (c) {
        return Api.getSla(c.id).then(function (xml) {
          return { comp: c, xml: xml, show: false, file: Util.safeName(c.name) + '.xml',
                   url: $window.URL.createObjectURL(new Blob([xml], { type: 'application/xml' })) };
        });
      }));
    }).then(function (arr) { $scope.slas = arr; }, function (e) { $scope.error = 'Cannot load SLA: ' + ((e && e.status) || 'error'); })
      .finally(function () { $scope.loading = false; });
    $scope.copy = function (s) {
      if (navigator.clipboard) { navigator.clipboard.writeText(s.xml); } else { window.prompt('Copy:', s.xml); }
    };
  }]);
})();
