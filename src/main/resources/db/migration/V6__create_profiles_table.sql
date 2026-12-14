CREATE TABLE public.profiles (
                                 user_id UUID PRIMARY KEY,

                                 display_name VARCHAR(80) NOT NULL,
                                 bio VARCHAR(1000),
                                 age SMALLINT,
                                 hometown VARCHAR(120),

                                 work_area_id UUID,
                                 tech_park VARCHAR(150),

                                 search_intent VARCHAR(16) NOT NULL,
                                 search_status VARCHAR(16) NOT NULL DEFAULT 'PAUSED',

                                 completed_at TIMESTAMPTZ,
                                 last_active_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                 created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                 updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

                                 CONSTRAINT fk_profiles_user
                                     FOREIGN KEY (user_id)
                                         REFERENCES public.users(id)
                                         ON DELETE CASCADE,

                                 CONSTRAINT fk_profiles_work_area
                                     FOREIGN KEY (work_area_id)
                                         REFERENCES public.areas(id)
                                         ON DELETE SET NULL,

                                 CONSTRAINT chk_profiles_display_name
                                     CHECK (
                                         display_name = btrim(display_name)
                                             AND display_name <> ''
                                         ),

                                 CONSTRAINT chk_profiles_age
                                     CHECK (
                                         age IS NULL
                                             OR age BETWEEN 1 AND 120
                                         ),

                                 CONSTRAINT chk_profiles_search_intent
                                     CHECK (
                                         search_intent IN ('NEED_ROOM', 'HAVE_ROOM')
                                         ),

                                 CONSTRAINT chk_profiles_search_status
                                     CHECK (
                                         search_status IN ('ACTIVE', 'PAUSED', 'COMPLETED')
                                         )
);

CREATE INDEX idx_profiles_work_area_id
    ON public.profiles(work_area_id);