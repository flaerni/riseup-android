# Getting RiseUp to work away from home (dummy-proof version)

This lets the RiseUp app control your Pi from anywhere with internet, not just
when you're on your home WiFi. You're reusing the domain you already set up
for Powrflats (`powrflats.lorisvelos.ch`) — you're just opening one more door
next to it.

You only need to do the router step below. The app already points at the
right address.

## What you need

- 5 minutes
- To be on your home WiFi (to reach the router's settings page)
- Your Fritz!Box admin password (same one you used for the Powrflats setup)

## Step 1 — Find your Pi's local IP address

1. On the Pi, run:
   ```
   hostname -I
   ```
2. Write down the first number it prints — something like `192.168.178.XX`.
   That's the Pi's address *inside* your home network.

## Step 2 — Open the Fritz!Box settings

1. On your phone or laptop (must be on home WiFi), open a browser and go to:
   ```
   http://fritz.box
   ```
2. Log in with your Fritz!Box password.

## Step 3 — Add the port forward

1. Go to **Internet** → **Permit Access** → **Port Sharing**
   (German UI: **Internet** → **Freigaben** → **Portfreigaben**).
2. Click **Add Device for Sharing** / **Neues Gerät für Portfreigaben**.
3. Pick your Raspberry Pi from the device list (it should show the IP from
   Step 1).
4. Add a new sharing / rule with these values:
   | Field | Value |
   |---|---|
   | Application | (leave as "other application" / custom) |
   | Protocol | TCP |
   | Port to the device (internal) | 3334 |
   | Port from the internet (external) | 3334 |
5. Save.

You should now see **3334** in the port list alongside the **80** and **443**
rules you already have for Powrflats. Leave those two alone — don't edit or
delete them.

## Step 4 — Test it

1. Turn off WiFi on your phone (use mobile data instead), so you're
   definitely going in through the internet, not the home network.
2. Open the RiseUp app.
3. Try creating or toggling an alarm.
4. If the list loads and changes save, you're done.

## Troubleshooting

| Symptom | Likely cause | Fix |
|---|---|---|
| App just spins / times out | Port forward not saved, or wrong internal IP | Redo Step 3, double-check the Pi's IP hasn't changed |
| Works on WiFi at home, not on mobile data | Port forward missing or blocked | Recheck Step 3 |
| Works on mobile data, not on home WiFi | Router doesn't loop back to itself (rare) | Not a big deal — just use WiFi calling as normal at home; this only affects testing from home network while off WiFi |
| Suddenly stops working after a while | Home public IP changed | You said your IP is static, so this shouldn't happen — if it does, check your ISP contract |

## One thing to know

This connection has no password and isn't encrypted — anyone who finds your
address and this exact port could send alarm commands to your Pi. That's a
different (weaker) situation than Powrflats, which is a proper HTTPS site.
It's a reasonable tradeoff for a personal alarm clock app, but don't treat
this port as equally protected.
