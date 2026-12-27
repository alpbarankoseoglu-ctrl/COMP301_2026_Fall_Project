# Live demonstration

## Preparation

Start Docker Desktop, then double-click **Start.cmd**. Allow extra time for the first build. Open [Current](http://localhost:8080) and a second private browser window. Close old demo tabs that may hold reservations. Use separate test emails and unique test passwords.

## Five-minute walkthrough

1. Find **Moda Pier** in Explore and select CCS2. Show point 101, its 150 kW rating and the sample price of ₺9.50/kWh. Point 102 at the same location is a different connector.
2. Click **Reserve**, then **Create account**. Use a test email and confirm. In the second window refresh Explore. Only point 101 should show as occupied. Cancel the first reservation and check that the point returns.
3. Reserve it again and click **Start charging**. Wait a few seconds. Each second simulates one minute. Stop, wait for the bill and check the calculation. For exactly two recorded seconds, 150 × 2 / 60 = 5.000 kWh and 5.000 × ₺9.50 = ₺47.50. A different duration gives a different result.
4. Open **My activity** and switch between Reservations, Sessions and Bills. Sign in as a second driver to show that the first driver’s history stays private.
5. Show the [architecture](architecture.png). Explain why the reservation must succeed before a session starts, and why a bill can arrive later. Open Swagger on ports 8081–8084. Use Test.cmd for automated checks before the presentation.

## Failure demonstration

From the project root, use a terminal while the application is running. Start a fresh session, run `docker compose stop billing` and then stop charging in the browser. The frontend should show partial availability and a pending bill. Wait a few seconds and run `docker compose start billing`. Leave the Bills tab open. As soon as Billing reconnects it consumes the queued event and the bill appears. If needed, inspect `docker compose logs --tail 40 billing charging`. Keep the broker running during this demonstration.

With Python 3.10 or later installed, `python scripts/outage.py` automates this experiment on a running local Compose stack. It temporarily stops Billing for every local user. Run it only on the dedicated demo instance.

## Questions to prepare for

- **Why four databases on one server?** Separate credentials enforce ownership. One PostgreSQL server keeps the laptop workload manageable but creates a shared failure point.
- **Why use a unique field for occupation?** A read followed by an insert could race. PostgreSQL accepts one occupied record per point and allows older rows with a null lock.
- **Why can a delivery happen twice?** Charging can lose the acknowledgement or crash after publishing. Billing uses the session ID as its primary key.
- **What if Charging fails after it claims a reservation?** Retry View session for that reservation. Claim and start support replay. An abandoned claim needs manual recovery if the driver never returns.
- **Why does the client poll?** This avoids a separate real-time channel. A stale result may temporarily display a free connector, but the database still enforces exclusivity.
