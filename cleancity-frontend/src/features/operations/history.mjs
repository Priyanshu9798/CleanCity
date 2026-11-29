/** Record committed changes only. Existing records without history retain an unknown past. */
export function recordChanges(before, after, actor, at = new Date().toISOString()) {
  for (const key of ['requests','complaints']) {
    const old = new Map(before[key].map(r => [r.id,r]));
    for (const r of after[key]) {
      const previous = old.get(r.id);
      if (!previous || previous.status !== r.status || previous.worker !== r.worker || previous.escalated !== r.escalated) {
        r.history = [...(previous?.history || []), {at, actor: actor || 'Unknown', from: previous?.status ?? null, to:r.status, previousWorker:previous?.worker ?? null, worker:r.worker ?? null, escalated:!!r.escalated}];
      }
    }
  }
}
