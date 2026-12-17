/* Wizard state held in sessionStorage: user, questionnaire answers, selections, risk scores. */
(function () {
  'use strict';

  angular.module('slaEditor').factory('Store', function () {
    var KEY = 'slaeditor.state.v1';

    function blank() {
      return {
        user: null,            // {id, name, surname}
        answers: {},           // compId -> [bool x15]
        threats: {},           // compId -> {threatId: true}
        threatInfo: {},        // compId -> {threatId: {name, stride, source}}
        riskMode: 'stride',    // 'stride' | 'threat'
        risk: {},              // compId -> {key: {values:[16], ...}}
        controls: {},          // compId -> {controlId: {name, stride}}
        metrics1: {},          // compId -> {metricId: {sel, in1, in2, ...}}
        metrics2: {},          // compId -> {metricId: ...}
        saved: {}              // step flags: {threats:true, ...}
      };
    }

    var state;
    try { state = JSON.parse(sessionStorage.getItem(KEY)) || blank(); } catch (e) { state = blank(); }

    var self = {
      state: state,
      save: function () { try { sessionStorage.setItem(KEY, JSON.stringify(self.state)); } catch (e) { /* quota */ } },
      reset: function () {
        var b = blank();
        Object.keys(self.state).forEach(function (k) { delete self.state[k]; });
        angular.extend(self.state, b);
        self.save();
      }
    };
    return self;
  });
})();
