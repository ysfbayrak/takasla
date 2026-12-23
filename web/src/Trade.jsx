import React, { useState, useEffect } from "react";
import { MessageCircle, ArrowRightLeft } from "lucide-react";
import { labels, fields, price } from "./ui";

function Thread({ o, me, run, request }) {
  const [messages, set] = useState([]);
  const url = "/offers/" + o.offer_id + "/messages";
  useEffect(() => {
    let live = true;
    const refresh = () =>
      request(url)
        .then((data) => {
          if (live) set(data);
        })
        .catch(() => {});
    refresh();
    const timer = setInterval(refresh, 7000);
    return () => {
      live = false;
      clearInterval(timer);
    };
  }, [url]);
  return (
    <section className="thread">
      <h3>Private messages</h3>
      {!messages.length && <small>No messages yet.</small>}
      {messages.map((m, i) => (
        <p key={i} className={m.sender_user_id === me ? "sent" : ""}>
          {m.content}
        </p>
      ))}
      <form
        className="row"
        onSubmit={(e) => {
          e.preventDefault();
          const form = e.currentTarget,
            data = fields(e);
          run(async () => {
            await request(url, data);
            form.reset();
            set(await request(url));
          });
        }}
      >
        <input
          required
          name="content"
          maxLength="2000"
          aria-label="Message"
          placeholder="Write a message…"
        />
        <button>Send</button>
      </form>
    </section>
  );
}

export default function Trade({ o, user, open, mutate, profile, run, request }) {
  const [chat, toggle] = useState(false);
  const sender = o.sender_user_id === user.user_id;
  const mine = sender ? "sender" : "receiver",
    other = sender ? "receiver" : "sender";
  const items = JSON.parse(o.items);
  const state = o.deal_status;
  const url = "/deals/" + o.deal_id + "/";
  const respond = (action) => mutate("/offers/" + o.offer_id + "/" + action + "?version=" + o.version, {});
  const own = o[mine + "_tracking_code"],
    theirs = o[other + "_tracking_code"];
  const amount = o.cash_difference * (sender ? 1 : -1);
  return (
    <article className="trade" id={"offer" + o.offer_id}>
      <div className="row">
        <button className="link" onClick={() => profile(o[other + "_user_id"])}>
          {o[other]} · #{o.offer_id}
        </button>
        <span className="badge">{labels[state || o.status]}</span>
      </div>
      <div className="exchange">
        {(sender ? ["Offered", "Requested"] : ["Requested", "Offered"]).map((role, i) => (
          <React.Fragment key={role}>
            {!!i && <ArrowRightLeft />}
            <div>
              <small>{i ? "You receive" : "You give"}</small>
              <h3>
                {items
                  .filter((x) => x.role === role)
                  .map((x) => x.title)
                  .join(", ")}
              </h3>
            </div>
          </React.Fragment>
        ))}
      </div>
      <p>
        {amount === 0
          ? "Items only"
          : (amount > 0 ? "You pay · " : "You receive · ") + price(Math.abs(amount))}
      </p>
      <div className="actions">
        <button className="soft" onClick={() => toggle(!chat)}>
          <MessageCircle size={17} /> Messages
        </button>
        {o.status === "Pending" &&
          (sender ? (
            <>
              <button onClick={() => open({ type: "editOffer", offer: o })}>Edit</button>
              <button className="danger" onClick={() => respond("cancel")}>
                Cancel offer
              </button>
            </>
          ) : (
            <>
              <button onClick={() => respond("accept")}>Accept</button>
              <button className="danger" onClick={() => respond("reject")}>
                Decline
              </button>
            </>
          ))}
      </div>
      {chat && <Thread {...{ o, me: user.user_id, run, request }} />}
      {state && state !== "Cancelled" && (
        <section className="shipment">
          <p>
            Your tracking number · {own || "Pending"}
            <br />
            Incoming shipment · {theirs || "Pending"}
          </p>
          {state === "ShipmentPending" && !own && (
            <form
              className="row"
              onSubmit={(e) => {
                e.preventDefault();
                mutate(url + "ship", fields(e));
              }}
            >
              <input
                name="value"
                required
                maxLength="100"
                aria-label="Tracking number"
                placeholder="Tracking number"
              />
              <button>Save tracking number</button>
            </form>
          )}
          <div className="actions">
            {state === "ShipmentPending" && !own && !theirs && (
              <button className="danger" onClick={() => mutate(url + "cancel", {})}>
                Cancel trade
              </button>
            )}
            {state === "InTransit" &&
              (o[mine + "_received_at"] ? (
                <small>Waiting for the other person to confirm receipt.</small>
              ) : (
                <button onClick={() => mutate(url + "receive", {})}>Confirm receipt</button>
              ))}
            {(own || theirs) && ["ShipmentPending", "InTransit"].includes(state) && (
              <button className="danger" onClick={() => open({ type: "dispute", url: url + "dispute" })}>
                Open dispute
              </button>
            )}
            {state !== "Disputed" && (
              <button className="link" onClick={() => open({ type: "report", deal: o.deal_id })}>
                Report trade
              </button>
            )}
          </div>
          {state === "Disputed" && (
            <p>An administrator is reviewing this dispute. The listings remain locked.</p>
          )}
          {state === "Completed" &&
            (o.rating ? (
              <p>Your rating · {o.rating}/5</p>
            ) : (
              <form
                onSubmit={(e) => {
                  e.preventDefault();
                  mutate(url + "review", fields(e));
                }}
              >
                <label>
                  Rate your trading partner
                  <select name="rating">
                    {[5, 4, 3, 2, 1].map((n) => (
                      <option value={n} key={n}>
                        {n} {n === 1 ? "star" : "stars"}
                      </option>
                    ))}
                  </select>
                </label>
                <textarea name="comment" aria-label="Comment" placeholder="Your comment" maxLength="2000" />
                <button>Submit review</button>
              </form>
            ))}
        </section>
      )}
    </article>
  );
}

export function Admin({ user, mutate }) {
  const act = (id, a) => mutate("/admin/" + id + "/" + a, {});
  return (
    <div className="panels">
      <section>
        <h2>Open reports ({user.reports.length})</h2>
        {user.reports.map((r) => (
          <article key={r.report_id}>
            <b>
              {r.username} · {r.title ? r.title + " (member #" + r.owner + ")" : "Trade #" + r.deal_id}
            </b>
            <p>{r.reason}</p>
            <div className="actions">
              {r.removable && (
                <button
                  className="danger"
                  onClick={() => {
                    if (window.confirm("Remove this listing and cancel the trade before shipment?"))
                      act(r.report_id, "removeBeforeShipment");
                  }}
                >
                  Cancel trade and remove listing
                </button>
              )}
              {r.listing_status === "Active" && (
                <button className="danger" onClick={() => act(r.listing_id, "remove")}>
                  Remove listing
                </button>
              )}
              <button onClick={() => act(r.report_id, "resolve")}>Mark resolved</button>
              <button className="soft" onClick={() => act(r.report_id, "dismiss")}>
                Dismiss
              </button>
            </div>
          </article>
        ))}
        <h2>Disputes ({user.disputes.length})</h2>
        {user.disputes.map((d) => (
          <article key={d.deal_id}>
            <b>
              Trade #{d.deal_id} · Members #{d.sender_user_id} and #{d.receiver_user_id}
            </b>
            <p>
              Tracking numbers · {d.sender_tracking_code || "—"} / {d.receiver_tracking_code || "—"}
            </p>
            <button onClick={() => act(d.deal_id, "resume")}>Resolve dispute and resume trade</button>
          </article>
        ))}
      </section>
      <section>
        <h2>Members</h2>
        {user.users.map((u) => (
          <article className="row" key={u.user_id}>
            <b>
              #{u.user_id} {u.username}
            </b>
            <button className="soft" onClick={() => act(u.user_id, u.is_suspended ? "restore" : "suspend")}>
              {u.is_suspended ? "Reactivate" : "Suspend"}
            </button>
          </article>
        ))}
      </section>
    </div>
  );
}
