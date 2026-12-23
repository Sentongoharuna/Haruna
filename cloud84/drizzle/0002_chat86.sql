CREATE TABLE keys86(account TEXT,device TEXT PRIMARY KEY,box TEXT NOT NULL);
--> statement-breakpoint
CREATE INDEX device86 ON keys86(account);
--> statement-breakpoint
CREATE TABLE mail86(seq INTEGER PRIMARY KEY AUTOINCREMENT,token TEXT NOT NULL,receiver TEXT NOT NULL,author TEXT NOT NULL,device TEXT NOT NULL,packet TEXT NOT NULL,proof TEXT NOT NULL,created INTEGER NOT NULL,expiry INTEGER NOT NULL,UNIQUE(receiver,author,token));
--> statement-breakpoint
CREATE INDEX deliver86 ON mail86(receiver,seq);
--> statement-breakpoint
CREATE INDEX stale86 ON mail86(expiry);
--> statement-breakpoint
CREATE TABLE media86(id TEXT PRIMARY KEY,owner TEXT NOT NULL,members TEXT NOT NULL,parts INTEGER NOT NULL,cursor INTEGER NOT NULL DEFAULT 0,expiry INTEGER NOT NULL);
--> statement-breakpoint
CREATE INDEX media_owner86 ON media86(owner,expiry);
--> statement-breakpoint
CREATE TABLE blocks86(file TEXT,part INTEGER,data TEXT NOT NULL,expiry INTEGER NOT NULL,PRIMARY KEY(file,part));
--> statement-breakpoint
CREATE INDEX blockexpiry86 ON blocks86(expiry);
--> statement-breakpoint
CREATE TABLE typing86(receiver TEXT,author TEXT,room TEXT,expiry INTEGER NOT NULL,PRIMARY KEY(receiver,author,room));
--> statement-breakpoint
CREATE INDEX typingexpiry86 ON typing86(expiry);
