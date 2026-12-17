/* Static UI data: questionnaire (thesis fig. 23), STRIDE, risk scale and OWASP factor tooltips.
 * Questionnaire->threat mapping is DEDUCED (SPEC.md): a "No" answer excludes the linked threats (thesis p.42). */
(function () {
  'use strict';
  angular.module('slaEditor').constant('Data', {
    questionnaire: [
      {
            "text": "Are the inputs from users subject to evaluation?",
            "threats": [
                  "Cross-Site Scripting (XSS)",
                  "Injection"
            ]
      },
      {
            "text": "Are the services offered in sessions?",
            "threats": [
                  "Broken Authentication and Session Management"
            ]
      },
      {
            "text": "Are the inputs from users subject to evaluation?",
            "threats": [
                  "Cross-Site Scripting (XSS)",
                  "Injection"
            ]
      },
      {
            "text": "Does the component expose a reference to an internal implementation object, such as a file, directory, or a key in a database?",
            "threats": [
                  "Insecure Direct Object References"
            ]
      },
      {
            "text": "Does the component expose data which can be originated by customer?",
            "threats": [
                  "Cross-Site Request Forgery (CSRF)"
            ]
      },
      {
            "text": "Does the component maintain account information?",
            "threats": [
                  "Account Hijacking"
            ]
      },
      {
            "text": "Has the service a state and computational resources?",
            "threats": [
                  "Advanced Persistent Threats (APTs)"
            ]
      },
      {
            "text": "Does the component host Sensible Data?",
            "threats": [
                  "Data Breaches",
                  "Sensitive Data Exposure"
            ]
      },
      {
            "text": "Are there multiple functionalities and a separated authentication server (single sign on solutions)? Are there security tokens?",
            "threats": [
                  "Missing Function Level Access Control"
            ]
      },
      {
            "text": "Are there mechanisms for link validation?",
            "threats": [
                  "Unvalidated Redirects and Forwards"
            ]
      },
      {
            "text": "Does the component expose services?",
            "threats": [
                  "Denial of Service"
            ]
      },
      {
            "text": "Does the component host Sensible Data?",
            "threats": [
                  "Data Breaches",
                  "Sensitive Data Exposure"
            ]
      },
      {
            "text": "Does the component offer AAA functionalities?",
            "threats": [
                  "Weak Identity, Credential & Access Management"
            ]
      },
      {
            "text": "Has the component an admin interface or does it manage different roles?",
            "threats": [
                  "Unauthorized access to admin interface"
            ]
      },
      {
            "text": "Does the component use authenticated requests?",
            "threats": [
                  "Man in the Middle attack"
            ]
      }
],
    stride: ['SPOOFING', 'TAMPERING', 'REPUDIATION', 'INFORMATION DISCLOSURE', 'DENIAL OF SERVICE', 'ELEVATION OF PRIVILEGES'],
    strideLabel: { 'SPOOFING': 'Spoofing', 'TAMPERING': 'Tampering', 'REPUDIATION': 'Repudiation',
                   'INFORMATION DISCLOSURE': 'Information Disclosure', 'DENIAL OF SERVICE': 'Denial of Service',
                   'ELEVATION OF PRIVILEGES': 'Elevation of Privileges' },
    levels: ['VERY LOW', 'LOW', 'MEDIUM', 'HIGH', 'CRITICAL'],
    levelColor: { 'VERY LOW': '#008000', 'LOW': '#d9d926', 'MEDIUM': '#ffa500', 'HIGH': '#ff0000', 'CRITICAL': '#ff00ff' },
    // ASSUMPTION (SPEC.md par.3 step 5: scale of minrisk NOT FOUND): index in this list = minrisk value
    baselineLabels: ['NONE', 'LOW', 'MODERATE', 'HIGH'],
    groups: [
      { name: 'Threat Agent Factors',     factors: [0, 1, 2, 3] },
      { name: 'Vulnerability Factors',    factors: [4, 5, 6, 7] },
      { name: 'Technical Impact Factors', factors: [8, 9, 10, 11] },
      { name: 'Business Impact Factors',  factors: [12, 13, 14, 15] }
    ],
    // OWASP Risk Rating Methodology (CC BY-SA), scores 0-9
    factors: [
      { name: 'Skill level', q: 'How technically skilled is this group of threat agents?', o: 'Security penetration skills (9), network and programming skills (6), advanced computer user (5), some technical skills (3), no technical skills (1)' },
      { name: 'Motive', q: 'How motivated is this group of threat agents to find and exploit this vulnerability?', o: 'Low or no reward (1), possible reward (4), high reward (9)' },
      { name: 'Opportunity', q: 'What resources and opportunity are required for this group of threat agents to find and exploit this vulnerability?', o: 'Full access or expensive resources required (0), special access or resources required (4), some access or resources required (7), no access or resources required (9)' },
      { name: 'Size', q: 'How large is this group of threat agents?', o: 'Developers (2), system administrators (2), intranet users (4), partners (5), authenticated users (6), anonymous Internet users (9)' },
      { name: 'Ease of discovery', q: 'How easy is it for this group of threat agents to discover this vulnerability?', o: 'Practically impossible (1), difficult (3), easy (7), automated tools available (9)' },
      { name: 'Ease of exploit', q: 'How easy is it for this group of threat agents to actually exploit this vulnerability?', o: 'Theoretical (1), difficult (3), easy (5), automated tools available (9)' },
      { name: 'Awareness', q: 'How well known is this vulnerability to this group of threat agents?', o: 'Unknown (1), hidden (4), obvious (6), public knowledge (9)' },
      { name: 'Intrusion detection', q: 'How likely is an exploit to be detected?', o: 'Active detection in application (1), logged and reviewed (3), logged without review (8), not logged (9)' },
      { name: 'Loss of confidentiality', q: 'How much data could be disclosed and how sensitive is it?', o: 'Minimal non-sensitive data disclosed (2), minimal critical data or extensive non-sensitive data disclosed (6), extensive critical data disclosed (7), all data disclosed (9)' },
      { name: 'Loss of integrity', q: 'How much data could be corrupted and how damaged is it?', o: 'Minimal slightly corrupt data (1), minimal seriously corrupt data (3), extensive slightly corrupt data (5), extensive seriously corrupt data (7), all data totally corrupt (9)' },
      { name: 'Loss of availability', q: 'How much service could be lost and how vital is it?', o: 'Minimal secondary services interrupted (1), minimal primary services interrupted or extensive secondary services interrupted (5), extensive primary services interrupted (7), all services completely lost (9)' },
      { name: 'Loss of accountability', q: 'Are the threat agents\' actions traceable to an individual?', o: 'Fully traceable (1), possibly traceable (7), completely anonymous (9)' },
      { name: 'Financial damage', q: 'How much financial damage will result from an exploit?', o: 'Less than the cost to fix the vulnerability (1), minor effect on annual profit (3), significant effect on annual profit (7), bankruptcy (9)' },
      { name: 'Reputation damage', q: 'Would an exploit result in reputation damage that would harm the business?', o: 'Minimal damage (1), loss of major accounts (4), loss of goodwill (5), brand damage (9)' },
      { name: 'Non-compliance', q: 'How much exposure does non-compliance introduce?', o: 'Minor violation (2), clear violation (5), high profile violation (7)' },
      { name: 'Privacy violation', q: 'How much personally identifiable information could be disclosed?', o: 'One individual (3), hundreds of people (5), thousands of people (7), millions of people (9)' }
    ]
  });
})();
