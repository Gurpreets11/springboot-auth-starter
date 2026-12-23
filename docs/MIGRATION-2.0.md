# Upgrade to 2.0 RC1
Install API Starter 2.0.0-RC1 first. Stop old writers, invalidate legacy refresh and reset tokens, and apply the appropriate consumer-owned migration in docs/migrations. Clients must replace refresh tokens after every successful refresh and serialize refresh requests. Existing access tokens may remain valid until expiry. Verify both projects before deployment.
