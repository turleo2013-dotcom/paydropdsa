# PayDrop

Client-side Fabric mod. When someone pays you on DonutSMP: animated card, counting number,
confetti and coin rain, 4 tiers (under 1M / 1M / 10M / 100M), custom sounds, combos,
goal bar and a top payer leaderboard.

## Build the .jar (free, in a web browser)
1. Make a GitHub account and a new repository.
2. Unzip this folder. In the repository choose "uploading an existing file", drag in everything inside, commit.
3. Check that `.github/workflows/build.yml` is there. Hidden folders are sometimes skipped: if so,
   use "Add file > Create new file", name it `.github/workflows/build.yml`, paste the contents.
4. Open the Actions tab, wait for "Build PayDrop", and download PayDrop-<your version>.
5. Unzip it. Put the .jar (not a -sources one) in your `mods` folder with Fabric Loader and Fabric API.

If a build is red, copy the error text and send it back to Claude.

## Commands
- /paydrop test 500K   (also 5M, 50M, 500M) fake payment, not saved to the leaderboard
- /paydrop top         leaderboard for 12 seconds
- /paydrop goal 100M   goal bar (0 hides it)
- /paydrop min 100K    ignore smaller payments
- /paydrop mute        sounds on/off
- /paydrop debug       logs unmatched "paid" lines to the game log
- /paydrop reset confirm

Expected chat line: `Name paid you $1.5M.` If real payments do nothing, send Claude the exact line.
Data is saved in config/paydrop.json (the leaderboard only counts payments seen while the mod is on).

## Server rules
The mod only reads chat and draws on your screen. DonutSMP does not pre-approve mods
(https://rules.donutsmp.net/), so using it is your responsibility.
