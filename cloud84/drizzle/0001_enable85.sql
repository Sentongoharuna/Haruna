CREATE TABLE people85 (h TEXT PRIMARY KEY, nick TEXT UNIQUE, company TEXT NOT NULL DEFAULT '', bio TEXT NOT NULL DEFAULT '', state TEXT NOT NULL DEFAULT 'Available', mobile TEXT UNIQUE, discover INTEGER NOT NULL DEFAULT 0, waiting INTEGER NOT NULL DEFAULT 0);
--> statement-breakpoint
CREATE TABLE links85 (pub TEXT PRIMARY KEY, owner TEXT NOT NULL, parent TEXT NOT NULL, born INTEGER NOT NULL, label TEXT NOT NULL, ref TEXT UNIQUE NOT NULL);
--> statement-breakpoint
CREATE INDEX family85 ON links85(owner,parent);
--> statement-breakpoint
CREATE TABLE approvals85 (ticket TEXT PRIMARY KEY, pub TEXT UNIQUE NOT NULL, label TEXT NOT NULL, expiry INTEGER NOT NULL);
--> statement-breakpoint
CREATE TABLE memo85 (k TEXT PRIMARY KEY, h TEXT NOT NULL, caller TEXT NOT NULL, made INTEGER NOT NULL, data TEXT NOT NULL, expiry INTEGER NOT NULL);
--> statement-breakpoint
CREATE INDEX mail85 ON memo85(h,made);
--> statement-breakpoint
CREATE TABLE token85 (pub TEXT PRIMARY KEY, token TEXT NOT NULL, expiry INTEGER NOT NULL);
