CREATE TABLE accounts (h TEXT PRIMARY KEY, pub TEXT NOT NULL UNIQUE, recovery TEXT NOT NULL UNIQUE, name TEXT NOT NULL DEFAULT '', photo TEXT NOT NULL DEFAULT '', touch INTEGER NOT NULL, private INTEGER NOT NULL DEFAULT 0);
--> statement-breakpoint
CREATE TABLE inbox (seq INTEGER PRIMARY KEY AUTOINCREMENT, recipient TEXT NOT NULL, body TEXT NOT NULL, expiry INTEGER NOT NULL);
--> statement-breakpoint
CREATE INDEX messages ON inbox(recipient,seq);
--> statement-breakpoint
CREATE INDEX expire ON inbox(expiry);
--> statement-breakpoint
CREATE TABLE guards (k TEXT PRIMARY KEY, n INTEGER NOT NULL, expiry INTEGER NOT NULL);
--> statement-breakpoint
CREATE INDEX stale ON guards(expiry);
--> statement-breakpoint
CREATE TABLE blocks (owner TEXT NOT NULL, peer TEXT NOT NULL, PRIMARY KEY(owner,peer));
--> statement-breakpoint
CREATE TABLE calls (id TEXT PRIMARY KEY,a TEXT NOT NULL,b TEXT NOT NULL,accepted INTEGER DEFAULT 0,expiry INTEGER NOT NULL);
--> statement-breakpoint
CREATE INDEX callees ON calls(b,expiry);
--> statement-breakpoint
CREATE INDEX callers ON calls(a,expiry);
--> statement-breakpoint
CREATE TABLE docs (id TEXT PRIMARY KEY, owner TEXT NOT NULL, version INTEGER NOT NULL, value TEXT NOT NULL, expiry INTEGER NOT NULL);
--> statement-breakpoint
CREATE TABLE access84 (h TEXT NOT NULL,id TEXT NOT NULL, PRIMARY KEY(h,id));
--> statement-breakpoint
CREATE TABLE chunks (file TEXT NOT NULL,part INTEGER NOT NULL,data TEXT NOT NULL,expiry INTEGER NOT NULL, PRIMARY KEY(file,part));
--> statement-breakpoint
CREATE INDEX gone ON chunks(expiry);
--> statement-breakpoint
CREATE TABLE reports (reporter TEXT NOT NULL,subject TEXT NOT NULL,at84 INTEGER NOT NULL, PRIMARY KEY(reporter,subject));
