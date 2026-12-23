# Known limitations

- The catalog and dashboard load complete result sets. Large datasets may increase memory use, traffic and log volume.
- The standard workload remains undefined. The two-second search target still requires a load test.
- Browser tests cover Chromium and a mobile viewport. Physical phones and other browsers remain untested.
- Sign-out clears the token from sessionStorage. A previously copied token remains valid until expiry unless the account is suspended.
- Local deployment uses HTTP. Public deployment and production security review remain outside the project scope.
- Listings use external HTTPS image links. The application does not host image files.
- Administrators can resume disputed shipments. The reports do not specify a final settlement rule for permanently lost parcels.
- Phase 1 leaves automatic offer expiry and penalties for false tracking numbers open.
