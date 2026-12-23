import React, { useEffect, useRef } from "react";
import {
  X,
  Camera,
  BookOpen,
  Headphones,
  Bike,
  Sofa,
  Shirt,
  PackageOpen,
  ArrowLeftRight,
} from "lucide-react";

export const labels = {
  Active: "Active",
  Locked: "Locked",
  Traded: "Traded",
  Removed: "Removed",
  Pending: "Pending",
  Accepted: "Accepted",
  Rejected: "Rejected",
  Cancelled: "Cancelled",
  ShipmentPending: "Awaiting shipment",
  InTransit: "In transit",
  Completed: "Completed",
  Disputed: "Disputed",
};
export const categories = [
  "Electronics",
  "Home & living",
  "Books",
  "Sports",
  "Clothing",
  "Hobbies",
  "Other",
];
export const conditions = ["New", "Like new", "Good", "Used"];
export const images = (l) => JSON.parse(l?.images || "[]");
export const fields = (e) => Object.fromEntries(new FormData(e.currentTarget));
export const price = (value) =>
  Number(value).toLocaleString("en-US", { style: "currency", currency: "TRY" });

export function Dialog({ title, close, children }) {
  const ref = useRef();
  useEffect(() => {
    ref.current.showModal();
  }, []);
  return (
    <dialog
      ref={ref}
      aria-label={title}
      onCancel={close}
      onClick={(e) => {
        if (e.target === ref.current) close();
      }}
    >
      <section>
        <div className="row">
          <h2>{title}</h2>
          <button className="icon" aria-label="Close" onClick={close}>
            <X />
          </button>
        </div>
        {children}
      </section>
    </dialog>
  );
}

export function Picture({ listing: l, index = 0 }) {
  const Icon =
    [Headphones, Sofa, BookOpen, Bike, Shirt, Camera][categories.indexOf(l.category)] || PackageOpen;
  const src = images(l)[index];
  return (
    <div className={"picture shade" + (l.listing_id % 4)}>
      <Icon size={68} strokeWidth={1.25} />
      {src && (
        <img key={src} src={src} alt={l.title} loading="lazy" onError={(e) => (e.target.hidden = true)} />
      )}
    </div>
  );
}

export function Hero() {
  return (
    <section className="hero">
      <div>
        <b>
          <ArrowLeftRight size={16} /> TAKASLA MARKETPLACE
        </b>
        <h1>
          Trade what you have.
          <br />
          <em>Find what you need.</em>
        </h1>
        <p>List an item and make an offer to another member.</p>
      </div>
      <svg viewBox="0 0 440 220" aria-hidden="true">
        <circle cx="226" cy="112" r="104" fill="#d9ead2" />
        <g fill="none" stroke="#20574b" strokeWidth="4" strokeLinecap="round" strokeLinejoin="round">
          <path d="M152 53Q213 -2 282 41m-21 4 21-4-7-20M299 172q-62 55-133 12m8 21-8-21 22-3" />
          <g transform="rotate(-12 125 118)">
            <path d="M65 108V92a60 60 0 0 1 120 0v18" strokeWidth="13" />
            <path d="M65 108V92a60 60 0 0 1 120 0v18" stroke="#ffad79" strokeWidth="6" />
            <rect x="50" y="98" width="40" height="67" rx="17" fill="#ff9566" />
            <rect x="161" y="98" width="40" height="67" rx="17" fill="#ff9566" />
            <rect x="75" y="96" width="20" height="71" rx="10" fill="#fff6de" />
            <rect x="156" y="96" width="20" height="71" rx="10" fill="#fff6de" />
          </g>
          <g transform="rotate(11 316 110)">
            <path d="M282 94l8-25h54l9 24" fill="#efad46" />
            <rect x="249" y="87" width="142" height="83" rx="14" fill="#fff9e6" />
            <path d="M250 111h140v36H250z" fill="#68b69d" />
            <circle cx="321" cy="129" r="36" fill="#f2b552" />
            <circle cx="321" cy="129" r="25" fill="#26594f" />
            <circle cx="313" cy="120" r="7" fill="#fff" />
            <path d="M363 99h13" />
          </g>
          <path d="M225 96v24m-12-12h24M393 42v20m-10-10h20M36 175v14m-7-7h14" />
        </g>
      </svg>
    </section>
  );
}

export function ListingForm({ listing: l, save }) {
  return (
    <form
      onSubmit={(e) => {
        e.preventDefault();
        const f = fields(e);
        save({
          ...f,
          version: l?.version,
          images: f.images
            .split("\n")
            .map((s) => s.trim())
            .filter(Boolean),
        });
      }}
    >
      <label>
        Listing title
        <input required name="title" maxLength="150" defaultValue={l?.title} />
      </label>
      <label>
        Description
        <textarea required name="description" maxLength="5000" defaultValue={l?.description} />
      </label>
      <div className="pair">
        {[
          ["category", "Category", categories],
          ["condition", "Condition", conditions],
        ].map(([key, name, list]) => (
          <label key={key}>
            {name}
            <select name={key} defaultValue={l?.[key]}>
              {[...new Set([...list, l?.[key]].filter(Boolean))].map((x) => (
                <option key={x}>{x}</option>
              ))}
            </select>
          </label>
        ))}
      </div>
      <label>
        Image URLs
        <textarea
          name="images"
          rows="3"
          defaultValue={images(l).join("\n")}
          placeholder="Enter up to 5 HTTPS links, one per line"
        />
      </label>
      <button>Save listing</button>
    </form>
  );
}

export function Proposal({ listing, offer, all, user, save }) {
  const receiver = listing?.user_id ?? offer.receiver_user_id;
  const selected = offer ? JSON.parse(offer.items).map((i) => i.id) : [listing.listing_id];
  return (
    <form
      onSubmit={(e) => {
        e.preventDefault();
        const f = new FormData(e.currentTarget);
        save({
          receiver,
          offered: f.getAll("offered").map(Number),
          requested: f.getAll("requested").map(Number),
          cash: f.get("cash"),
          version: offer?.version,
        });
      }}
    >
      {[
        [user.user_id, "offered", "Items you offer"],
        [receiver, "requested", "Items you request"],
      ].map(([uid, key, title]) => (
        <fieldset key={key}>
          <legend>{title}</legend>
          {all
            .filter((l) => l.user_id === uid)
            .map((l) => (
              <label className="check" key={l.listing_id}>
                <input
                  type="checkbox"
                  name={key}
                  value={l.listing_id}
                  defaultChecked={selected.includes(l.listing_id)}
                />
                {l.title}
              </label>
            ))}
        </fieldset>
      ))}
      <label>
        Cash difference (TRY)
        <input type="number" name="cash" required step=".01" defaultValue={offer?.cash_difference ?? 0} />
      </label>
      <small>
        Enter a positive amount to pay or a negative amount to receive. Settle the difference outside
        Takasla.
      </small>
      <button>Send offer</button>
    </form>
  );
}
