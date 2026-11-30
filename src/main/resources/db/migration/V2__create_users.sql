CREATE TABLE users (
                       id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

                       email VARCHAR(254) NOT NULL,
                       password_hash VARCHAR(255) NOT NULL,

                       account_status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',

                       email_verified_at TIMESTAMPTZ,
                       deletion_requested_at TIMESTAMPTZ,

                       created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
                       updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

                       CONSTRAINT uq_users_email
                           UNIQUE (email),

                       CONSTRAINT chk_users_email_normalized
                           CHECK (
                               email = lower(btrim(email))
                                   AND email <> ''
                               ),

                       CONSTRAINT chk_users_account_status
                           CHECK (
                               account_status IN (
                                                  'ACTIVE',
                                                  'DEACTIVATED',
                                                  'SUSPENDED',
                                                  'PENDING_DELETION'
                                   )
                               )
);