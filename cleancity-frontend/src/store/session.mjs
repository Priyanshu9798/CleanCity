// Absolute demo session lifetime; production must enforce server token expiry.
export const SESSION_MS=8*60*60*1000;
export const expired=(expiresAt,now=Date.now())=>!Number.isFinite(expiresAt)||now>=expiresAt;
