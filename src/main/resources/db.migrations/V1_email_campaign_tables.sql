CREATE TABLE email_history (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL,
    email_template STRING NOT NULL,
    subject STRING NOT NULL,
    scheduled_time TIMESTAMP NOT NULL,
    status STRING NOT NULL DEFAULT 'pending', -- it can be pending, failed or sent
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);


CREATE INDEX idx_email_history_pending
    ON email_history (status, scheduled_time);

CREATE TABLE email_schedule_config (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    day_offset INT NOT NULL,
    email_template STRING NOT NULL,
    subject STRING NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);
--INSERT INTO email_schedule_config (day_offset, email_template, subject)
--VALUES
--(1, 'fastpixStreamingPulse', 'Why FastPix? Our story and motivations'),
--(4, 'fastpixOnDemandVideo', 'Get started – see what you can build with FastPix VOD'),
--(5, 'fastpixLivestream, 'Get started – see what you can build with FastPix Live'),
--(9, 'fastpixVideoData', 'Get started – smart streaming with FastPix Video Data');


