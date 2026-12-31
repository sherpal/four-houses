# Four Houses Cup

The children earn points for their houses by doing their chores (a small wink at Harry Potter's
House Cup), in a web app written in Scala (with [Scala.js](https://www.scala-js.org),
[Laminar](https://laminar.dev) and [UI5's web components](https://sherpal.github.io/laminar-ui5-demo/)),
in French, served by GitHub Pages. The points are kept in a Google spreadsheet, used as a personal
database.

Once signed in with Google, the app creates a spreadsheet ("La Coupe des Quatre Maisons"), or uses
one that the user already has (its URL pasted; the spreadsheet's id is kept in the browser's local
storage). The spreadsheet has a sheet per table (`Paramètres`, `Maisons`, `Membres`, `Actions`,
`Récompenses`, `Saisons`, `Opérations`, see `shared/src/main/scala/models/sheets/Tables.scala`): its
format is a header row, then a row per element, its id first. The scores are not kept: they are
computed from the operations (`models.Scores`).

For now, the app has the settings of the family (houses, members, catalogue of actions, rewards,
rules and parental PIN), giving and taking points (`#/points`: who, which action or how many free
points, then validate; each device asks once which parent uses it, kept in its local storage), the
history (`#/historique`: the operations, filtered, each one can be cancelled or restored; a
cancelled operation stays in the spreadsheet, marked), and the dashboard as home page: the great
hall of a castle, for the whole family on a tablet (in full screen), with the houses' banners and
hourglasses of gems, the children's way to their rewards and the last good actions. It reads the
spreadsheet every 30 seconds and celebrates the new points (and rewards); once the Google access
token expired, it keeps the scores, with a button to sign in again. The seasons (a week, a month, a
quarter or custom dates) are in the settings; once a season ended, the first device to read the
spreadsheet closes it (its ranking is kept, the cup goes to the house with the most points, several
on a tie) and starts the next one, as long (unless the family turned that off). The dashboard
celebrates the cup, and shows the cups won on the banners. Each child has a path to their rewards
(`#/recompenses`, also a tap on them in the dashboard): the rewards reached are recorded in the
sheet `Récompenses débloquées` (once per season for a renewable one, once ever for the others),
and stay won until a parent marks them used (behind the parental PIN). That is the first version
of the spec.

## Run locally

You need sbt, and Node.js 22.12 or later (see `.nvmrc`). Once the Google client is set up (see
below), link the Scala code, again at each change:

```bash
sbt ~frontend/fastLinkJS
```

and, in another terminal, start Vite:

```bash
cd frontend && npm install && npm run dev
```

The app is at http://localhost:3000/four-houses-rewards/. To build it as GitHub Pages serves it (in
`frontend/dist`): `sbt buildFrontend`.

## Google Sheets

The app reads and writes the spreadsheet as the user, through the Google Sheets API (free), from
the browser: Google's page, in a popup, gives it an access token, valid an hour (then the user
signs in again, in a click). It needs an OAuth client of type "Web application", once:

1. In the [Google Cloud console](https://console.cloud.google.com), create a project (or reuse
   Wheel of Fun's), and enable the **Google Sheets API** for it (APIs & Services > Library).
2. In **Google Auth Platform**, configure the consent screen: the "External" audience, any app
   name, your email, and add the Google accounts that will use the app as **test users**
   (Audience). The app stays in "Testing": Google warns that it has not verified the app (continue).
3. In **Clients**, create a client of type **Web application**, with these **Authorized JavaScript
   origins** (no redirect URI):
   * `http://localhost:3000` (`npm run dev`);
   * `https://<your GitHub user>.github.io` (GitHub Pages).

   Google may take a few minutes to know them.
4. Put its **client ID** (`….apps.googleusercontent.com`) in `frontend/.env`
   (`VITE_GOOGLE_CLIENT_ID=…`), and restart Vite. The client ID is not a secret (anyone can read it
   in the page): commit it, GitHub Pages' build needs it. The app does not use the client's secret.

### Changing the spreadsheet's format

The spreadsheet keeps the version of its format (the row `Version du tableur` of `Paramètres`). A
column added at the end of a sheet needs nothing (the app adds the missing columns and sheets).
Any other change (a column removed, moved or renamed, values written differently) needs a
migration, in `shared/src/main/scala/models/sheets/Migrations.scala`: the next version, the sheets
it rewrites, and how (on their rows, headers included). It must leave a sheet already in the new
format as it is (two devices may run it at once). When the app opens a spreadsheet of an older
version, it runs the migrations it misses, before anything else; a spreadsheet of a newer version
was migrated by a newer app: this one asks to load the page again, and no longer reads or writes it
(it checks the version before each read and write).

## GitHub Pages

`.github/workflows/deploy-github-pages.yml` builds the app at each push on `main`, and pushes it
(`frontend/dist`) to the repository `four-houses-rewards`, whose Pages serve it at
`https://<your GitHub user>.github.io/four-houses-rewards/` (the path is Vite's `base`, in
`frontend/vite.config.js`: change it if that repository has another name). Once:

1. Create the repository `four-houses-rewards` on GitHub, with a first commit on `main` (a README).
2. In its settings, Pages: "Deploy from a branch", `main`, `/ (root)`.
3. Create a token allowed to push to it (a fine-grained personal access token, with "Contents:
   Read and write" on that repository), and add it to this repository's secrets (Settings >
   Secrets and variables > Actions) as `API_TOKEN_GITHUB`.

## Sub-projects

* `frontend`: the app, in the browser (Laminar and UI5's web components), packaged by Vite;
* `shared`: code that does not depend on the browser (cross-compiled for the JVM too, e.g. to test
  it there): the houses' points in the spreadsheet (`models`), and the texts of the UI
  (`services.i18n`).

The Google Sheets client comes from Wheel of Fun.
