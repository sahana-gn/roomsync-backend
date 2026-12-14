CREATE TABLE areas (
                       id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

                       city VARCHAR(80) NOT NULL,
                       name VARCHAR(120) NOT NULL,

                       CONSTRAINT chk_areas_city
                           CHECK (
                               city = btrim(city)
                                   AND city <> ''
                               ),

                       CONSTRAINT chk_areas_name
                           CHECK (
                               name = btrim(name)
                                   AND name <> ''
                               )
);

CREATE UNIQUE INDEX uq_areas_city_name
    ON areas (lower(city), lower(name));