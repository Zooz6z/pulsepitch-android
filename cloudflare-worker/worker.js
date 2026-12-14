export default {
  async fetch(request) {
    const url = new URL(request.url);
    const league = url.searchParams.get("league") || "all";
    const type = url.searchParams.get("type") || "scoreboard";
    const dates = url.searchParams.get("dates") || "";
    const eventId = url.searchParams.get("event") || "";

    let upstream = "";
    let ttl = 8;
    if (type === "standings") {
      upstream = `https://site.api.espn.com/apis/v2/sports/soccer/${league}/standings`;
      ttl = 300;
    } else if (type === "summary" && eventId) {
      upstream = `https://site.api.espn.com/apis/site/v2/sports/soccer/${league}/summary?event=${eventId}`;
      ttl = 8;
    } else {
      upstream = `https://site.api.espn.com/apis/site/v2/sports/soccer/${league}/scoreboard${dates ? "?dates=" + dates : ""}&limit=100`;
      ttl = 8;
    }

    const res = await fetch(upstream, { cf: { cacheTtl: ttl, cacheEverything: true } });
    const headers = new Headers(res.headers);
    headers.set("Access-Control-Allow-Origin", "*");
    headers.set("Cache-Control", `public, max-age=${ttl}`);
    return new Response(res.body, { status: res.status, headers });
  }
};
