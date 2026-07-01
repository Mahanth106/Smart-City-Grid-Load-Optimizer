-- ============================================================
-- Seed Data for Smart City Grid
-- ============================================================
USE smart_city_grid;

-- Substations
INSERT INTO substations (name, max_load_kw, location) VALUES
('Substation Alpha', 180000.00, 'North District'),
('Substation Beta',  160000.00, 'South District'),
('Substation Gamma', 160000.00, 'Central District'),
('Substation Delta', 100000.00, 'East District');

-- Zones with polygon geometry for custom rendering
INSERT INTO zones (zone_name, rated_capacity_kw, substation_id, geometry_json) VALUES
('Zone-A1', 85000.00, 1, '{"polygon":[[50,50],[200,50],[200,180],[50,180]],"label_offset":[100,115]}'),
('Zone-A2', 65000.00, 1, '{"polygon":[[220,50],[370,50],[370,180],[220,180]],"label_offset":[270,115]}'),
('Zone-B1', 70000.00, 2, '{"polygon":[[50,210],[200,210],[200,340],[50,340]],"label_offset":[100,275]}'),
('Zone-B2', 45000.00, 2, '{"polygon":[[220,210],[370,210],[370,340],[220,340]],"label_offset":[270,275]}'),
('Zone-C1', 80000.00, 3, '{"polygon":[[400,50],[580,50],[580,180],[400,180]],"label_offset":[465,115]}'),
('Zone-D1', 45000.00, 4, '{"polygon":[[400,210],[580,210],[580,340],[400,340]],"label_offset":[465,275]}');

-- Default admin operator (password: admin123, bcrypt hash)
INSERT INTO operators (name, role, password_hash, email) VALUES
('Admin', 'ADMIN', '$2a$10$dXJ3SW6G7P50lGmMQgel6uVktDQd3Q5Hk0JFUTqAT.FWhsmqVMLwe', 'admin@smartcity.local'),
('Operator1', 'OPERATOR', '$2a$10$dXJ3SW6G7P50lGmMQgel6uVktDQd3Q5Hk0JFUTqAT.FWhsmqVMLwe', 'op1@smartcity.local'),
('Viewer1', 'VIEWER', '$2a$10$dXJ3SW6G7P50lGmMQgel6uVktDQd3Q5Hk0JFUTqAT.FWhsmqVMLwe', 'viewer@smartcity.local');

-- Renewable Energy Sources
INSERT INTO renewable_sources (zone_id, source_type, rated_capacity_kw, current_output_kw) VALUES
(1, 'SOLAR', 200.00, 0),
(3, 'SOLAR', 350.00, 0),
(5, 'WIND',  500.00, 0),
(6, 'SOLAR', 150.00, 0);

-- Generate 10,000 meters across 6 zones
-- Distribution: Zone-A1: 2000, Zone-A2: 1500, Zone-B1: 2500, Zone-B2: 1000, Zone-C1: 2000, Zone-D1: 1000
-- This is done via a stored procedure for efficiency

DROP PROCEDURE IF EXISTS sp_seed_meters;

DELIMITER //
CREATE PROCEDURE sp_seed_meters()
BEGIN
    DECLARE i INT DEFAULT 0;
    DECLARE v_zone INT;
    DECLARE v_type VARCHAR(20);
    DECLARE v_rated DECIMAL(8,2);
    DECLARE v_rand DOUBLE;

    WHILE i < 10000 DO
        -- Assign zone based on distribution
        IF i < 2000 THEN SET v_zone = 1;
        ELSEIF i < 3500 THEN SET v_zone = 2;
        ELSEIF i < 6000 THEN SET v_zone = 3;
        ELSEIF i < 7000 THEN SET v_zone = 4;
        ELSEIF i < 9000 THEN SET v_zone = 5;
        ELSE SET v_zone = 6;
        END IF;

        -- Assign consumer type (70% residential, 20% commercial, 10% industrial)
        SET v_rand = RAND();
        IF v_rand < 0.70 THEN
            SET v_type = 'RESIDENTIAL';
            SET v_rated = ROUND(0.5 + RAND() * 2.5, 2);
        ELSEIF v_rand < 0.90 THEN
            SET v_type = 'COMMERCIAL';
            SET v_rated = ROUND(5 + RAND() * 45, 2);
        ELSE
            SET v_type = 'INDUSTRIAL';
            SET v_rated = ROUND(50 + RAND() * 450, 2);
        END IF;

        INSERT INTO meters (zone_id, consumer_type, rated_load_kw)
        VALUES (v_zone, v_type, v_rated);

        SET i = i + 1;
    END WHILE;
END //
DELIMITER ;

-- Execute meter seeding
CALL sp_seed_meters();

-- Clean up
DROP PROCEDURE IF EXISTS sp_seed_meters;
