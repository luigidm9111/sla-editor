/* SLA Editor - AngularJS 1.5 + ngRoute (hash routes, as in the 2015/2016 original) */
(function () {
  'use strict';

  var app = angular.module('slaEditor', ['ngRoute']);

  // Wizard steps, exact order from the thesis (fig. 21)
  app.constant('STEPS', [
    { label: 'Start',                      route: '/start' },
    { label: 'Insert System Detail',       route: '/system' },
    { label: 'Threat Modeling',            route: '/threats' },
    { label: 'Ranking',                    route: '/ranking' },
    { label: 'Select Security Controls',   route: '/controls' },
    { label: 'Select Security Metrics (1)', route: '/metrics1' },
    { label: 'Select Security Metrics (2)', route: '/metrics2' },
    { label: 'SLA Overview',               route: '/sla' }
  ]);

  app.config(['$routeProvider', '$httpProvider', function ($routeProvider, $httpProvider) {
    function r(path, tpl, ctrl) {
      $routeProvider.when(path, { templateUrl: 'views/' + tpl + '.html', controller: ctrl });
    }
    r('/welcome',  'welcome',  'WelcomeCtrl');
    r('/uml',      'uml',      'UmlCtrl');
    r('/start',    'start',    'StartCtrl');
    r('/system',   'system',   'SystemCtrl');
    r('/threats',  'threats',  'ThreatsCtrl');
    r('/ranking',  'ranking',  'RankingCtrl');
    r('/controls', 'controls', 'ControlsCtrl');
    r('/metrics1', 'metrics1', 'Metrics1Ctrl');
    r('/metrics2', 'metrics2', 'Metrics2Ctrl');
    r('/sla',      'sla',      'SlaCtrl');
    r('/assistant','assistant','AssistantCtrl');
    $routeProvider.otherwise({ redirectTo: '/welcome' });

    // Network / server failures are surfaced to the user: no fake fallback data.
    $httpProvider.interceptors.push(['$q', '$rootScope', function ($q, $rootScope) {
      return {
        responseError: function (rej) {
          if (rej.status <= 0 || rej.status >= 500) {
            $rootScope.apiError = (rej.status <= 0)
              ? 'The server did not respond (' + rej.config.url + '). Check that the backend is running and try again.'
              : 'The server returned an error ' + rej.status + ' for ' + rej.config.url + '.';
          }
          return $q.reject(rej);
        }
      };
    }]);
  }]);

  app.run(['$rootScope', '$location', 'STEPS', 'Store', function ($rootScope, $location, STEPS, Store) {
    $rootScope.Store = Store;
    $rootScope.STEPS = STEPS;
    $rootScope.clearError = function () { $rootScope.apiError = null; };
    $rootScope.$on('$routeChangeStart', function () { $rootScope.apiError = null; $rootScope.navOpen = false; });
    $rootScope.$on('$routeChangeSuccess', function () { window.scrollTo(0, 0); });
  }]);

  app.controller('MainCtrl', ['$scope', '$location', 'STEPS', 'Store', function ($scope, $location, STEPS, Store) {
    $scope.isAssistant = function () { return $location.path() === '/assistant'; };
    $scope.isHome = function () { return $location.path() === '/welcome' || $location.path() === '/uml'; };
    // 1-based index of the current wizard step, 0 outside the wizard
    $scope.wizardStep = function () {
      var p = $location.path();
      for (var i = 0; i < STEPS.length; i++) { if (STEPS[i].route === p) { return i + 1; } }
      return 0;
    };
    $scope.restart = function () { Store.reset(); };
    $scope.stepsOpen = false;
    $scope.$on('$routeChangeSuccess', function () { $scope.stepsOpen = false; });
    $scope.toggleSteps = function () { $scope.stepsOpen = !$scope.stepsOpen; };
    $scope.canGoTo = function (i) {
      // already-visited steps (before the current one) are clickable once registered
      return i > 0 && (i + 1) < $scope.wizardStep() && !!Store.state.user;
    };
    $scope.go = function (i) {
      if ($scope.canGoTo(i)) { $location.path(STEPS[i].route); $scope.stepsOpen = false; }
    };
  }]);
})();
