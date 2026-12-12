import { onDocumentWritten } from "firebase-functions/v2/firestore";
import { initializeApp } from "firebase-admin/app";
import { getFirestore } from "firebase-admin/firestore";
import { getMessaging } from "firebase-admin/messaging";

initializeApp();

const PRAYER_NAMES: Record<string, string> = {
  FAJR: "Fajr",
  DHUHR: "Dhuhr",
  ASR: "Asr",
  MAGHRIB: "Maghrib",
  ISHA: "Isha",
};

/**
 * Sends a push notification to the friend when a user newly marks a prayer as done.
 * Triggers on: pairs/{pairId}/days/{dayId} where dayId is "{date}_{uid}".
 *
 * Requires Firebase Blaze plan (Cloud Functions). Data: only names + prayer check-offs.
 */
export const notifyFriendOnPrayer = onDocumentWritten(
  "pairs/{pairId}/days/{dayId}",
  async (event) => {
    const before = event.data?.before?.data();
    const after = event.data?.after?.data();
    if (!after) return; // deleted

    const beforePrayers = new Set<string>((before?.prayers as string[]) || []);
    const afterPrayers = (after.prayers as string[]) || [];
    const newlyCompleted = afterPrayers.filter((p) => !beforePrayers.has(p));
    if (newlyCompleted.length === 0) return; // no new check-off (or unmark)

    const actorUid = (after.uid as string) || "";
    const pairId = event.params.pairId as string;
    if (!actorUid || !pairId) return;

    const db = getFirestore();
    const pairSnap = await db.collection("pairs").doc(pairId).get();
    if (!pairSnap.exists) return;
    const pair = pairSnap.data() || {};

    const members = (pair.members as string[]) || [];
    const friendUid = members.find((m) => m !== actorUid);
    if (!friendUid) return;

    const names = (pair.names as Record<string, string>) || {};
    const tokens = (pair.tokens as Record<string, string>) || {};
    const friendToken = tokens[friendUid];
    if (!friendToken) return;

    const actorName = names[actorUid] || (after.name as string) || "Your friend";
    // Notify for the most recently added prayer (usually one at a time).
    const prayerKey = newlyCompleted[newlyCompleted.length - 1];
    const prayerName = PRAYER_NAMES[prayerKey] || prayerKey;

    await getMessaging().send({
      token: friendToken,
      notification: {
        title: "Sakina",
        body: `${actorName} prayed ${prayerName}`,
      },
      data: {
        type: "friend_prayed",
        pairId,
        actorUid,
        prayer: prayerKey,
      },
      android: {
        priority: "high",
        notification: {
          channelId: "prayer_reminders",
        },
      },
    });
  }
);
