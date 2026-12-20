/* OWASP Risk Rating calculation (SPEC.md par.6; thesis pp. 22-28, fig. 6-7). */
(function () {
  'use strict';

  angular.module('slaEditor').factory('Risk', ['Data', function (Data) {
    function avg(a, from, to) {
      var s = 0, n = 0;
      for (var i = from; i < to; i++) { s += Number(a[i]) || 0; n++; }
      return s / n;
    }
    function band(x) { return x < 3 ? 0 : (x < 6 ? 1 : 2); }          // LOW / MEDIUM / HIGH
    // rows: impact LOW, MEDIUM, HIGH; cols: likelihood LOW, MEDIUM, HIGH -> index in Data.levels
    // Note->VERY LOW (assumption, SPEC.md par.6)
    var MATRIX = [[0, 1, 2], [1, 2, 3], [2, 3, 4]];

    function compute(v) {
      var likelihood = avg(v, 0, 8);
      var tech = avg(v, 8, 12), biz = avg(v, 12, 16);
      var impact = biz > 0 ? biz : tech;      // business impact, when evaluable, is the global one (p.27)
      var idx = MATRIX[band(impact)][band(likelihood)];
      return { likelihood: likelihood, impact: impact, index: idx, level: Data.levels[idx], color: Data.levelColor[Data.levels[idx]] };
    }
    function fmt(x) { return String(Math.round(x * 1000) / 1000); }
    function zeros() { var a = []; for (var i = 0; i < 16; i++) { a.push(0); } return a; }

    // order of the 16 values = order of the backend factor names
    var factors = ['skillLevel', 'motive', 'opportunity', 'size', 'easeOfDiscovery', 'easeOfExploit', 'awareness', 'intrusionDetection',
      'lossOfConfidentiality', 'lossOfIntegrity', 'lossOfAvailability', 'lossOfAccountability',
      'financialDamage', 'reputationDamage', 'nonCompliance', 'privacyViolation'];
    return { factors: factors, compute: compute, fmt: fmt, zeros: zeros };
  }]);
})();
