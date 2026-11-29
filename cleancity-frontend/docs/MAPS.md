# Map integration
React Leaflet 4 + Leaflet 1.9 on React 18. No Google API key. Default OSM tiles require attribution, network access and compliance with https://operations.osmfoundation.org/policies/tiles/. For production configure VITE_MAP_TILE_URL and VITE_MAP_ATTRIBUTION for an appropriate tile provider. Do not bulk-download or offline-cache public OSM tiles.

Complaint picker stores optional lat/lng in existing form data (strings; backend should validate and convert to numeric WGS84 coordinates). GPS requires HTTPS or localhost and user permission. Existing records without coordinates are intentionally omitted. Center markers require lat/lng in center records. No fabricated coordinates for existing centers.

Citizen tracking and worker route use a fixed illustrative Bhopal route. Admin operations map shows the demo vehicle and scoped complaint coordinates. No real routing, fleet feed, ETA, heatmap or ward polygon data. Future backend should authorize GPS updates and publish scoped STOMP events; replace the demo timer with subscribed coordinates. No live GPS is sent by this module.
