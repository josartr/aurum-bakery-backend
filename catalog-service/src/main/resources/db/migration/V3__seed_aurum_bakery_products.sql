DELETE FROM products
WHERE name IN (
    'Audífonos Studio Pro ANC',
    'Teclado Mecánico Low-Profile',
    'Monitor 27" 4K IPS Calibrado',
    'Dock Thunderbolt 4 Pro'
);

INSERT INTO products (name, description, price, stock, category, image_url, active)
SELECT v.name, v.description, v.price, v.stock, v.category, v.image_url, TRUE
FROM (
    VALUES
        ('Macarons', 'Caja de macarons artesanales de almendra con una selección de rellenos de temporada.', 18990.00, 20, 'Pasteles', '/assets/images/product_macarons_1794710284612.jpg'),
        ('Entremet de chocolate', 'Mousse de chocolate al 64%, caramelo salado y crocante de avellana.', 5990.00, 18, 'Pasteles', '/assets/images/product_entremet_1794710284277.jpg'),
        ('Tarta de frutos rojos', 'Crema de vainilla natural, frutos rojos frescos y masa sablée de mantequilla.', 28900.00, 10, 'Pasteles', '/assets/images/product_tarta_frutos_rojos_1794711903504.jpg'),
        ('Éclairs artesanales', 'Bocados de pâte à choux rellenos de crema pastelera y glaseado espejo.', 14900.00, 16, 'Pasteles', '/assets/images/product_eclairs_artesanal_1794711903262.jpg'),
        ('Choux craquelin', 'Bocaditos de masa choux con cubierta craquelin crocante y rellenos suaves.', 11900.00, 16, 'Pasteles', '/assets/images/product_choux_craquelin_1794714160423.jpg'),
        ('Croissant clásico', 'Croissant sin relleno de hojaldre dorado, elaborado con mantequilla fermentada.', 3900.00, 35, 'Bollería', '/assets/images/product_viennoiserie_1794710283251.jpg'),
        ('Croissant relleno artesanal', 'Hojaldre tibio de mantequilla relleno al gusto con nuestras cremas artesanales.', 5200.00, 28, 'Bollería', '/assets/images/product_croissant_relleno_1794713189507.jpg'),
        ('Pain au chocolat', 'Hojaldre francés de mantequilla relleno con dos barras de chocolate amargo al 70%.', 4400.00, 30, 'Bollería', '/assets/images/product_pain_au_chocolat_1794714161203.jpg'),
        ('Medialunas artesanales', 'Medialunas tiernas de mantequilla bañadas en almíbar sutil de vainilla y cítricos.', 9800.00, 24, 'Bollería', '/assets/images/product_medialunas_1794713189276.jpg'),
        ('Cinnamon roll', 'Masa brioche, canela de Ceylán y glaseado suave de queso crema.', 4590.00, 25, 'Bollería', '/assets/images/product_cinnamon_roll_1794710284958.jpg'),
        ('Cookies de chocolate', 'Cookies estilo atelier con centro fundente de chocolate al 55% y sal de mar.', 3900.00, 32, 'Galletas', '/assets/images/product_cookies_1794710286252.jpg'),
        ('Sablés de vainilla y limón', 'Galletas bretonas de mantequilla con borde cristalizado en azúcar rubia y ralladura de limón.', 12900.00, 20, 'Galletas', '/assets/images/product_sables_limon_1794714157146.jpg'),
        ('Cookies de pistacho y frambuesa', 'Galletas suaves con pasta de pistacho tostado, chocolate blanco y frambuesa liofilizada.', 15900.00, 18, 'Galletas', '/assets/images/product_cookies_pistacho_1794714159697.jpg'),
        ('Torta Aurum', 'Torta elegante y personalizable para celebrar tus momentos más importantes.', 40990.00, 8, 'Tortas', '/assets/images/product_torta_aurum_1794710285080.jpg'),
        ('Torta de Hojarasca', 'Láminas crocantes de hojarasca artesanal con manjar de campo y merengue tostado.', 38900.00, 8, 'Tortas', '/assets/images/product_torta_hojarasca_1794713189775.jpg'),
        ('Torta Tres Leches', 'Bizcocho esponjoso embebido en tres leches con merengue suizo ligeramente tostado.', 34900.00, 9, 'Tortas', '/assets/images/product_torta_tres_leches_1794713190692.jpg'),
        ('Torta Pompadour', 'Capas de hojarasca artesanal rellenas con crema de plátano natural y manjar artesanal.', 40900.00, 7, 'Tortas', '/assets/images/product_torta_pompadour_1794714159262.jpg'),
        ('Torta Sacher', 'Bizcocho vienés de cacao oscuro, confitura de damasco y glaseado espejo brillante.', 29900.00, 10, 'Tortas', '/assets/images/product_torta_sacher_1794714159360.jpg'),
        ('Torta Ópera', 'Capas de bizcocho de almendra embebidas en espresso, crema de café y ganache 70%.', 31900.00, 9, 'Tortas', '/assets/images/product_torta_sacher_opera_1794713191123.jpg'),
        ('Torta Tiramisú', 'Soletillas embebidas en espresso, crema sedosa de mascarpone y cacao holandés.', 28900.00, 10, 'Tortas', '/assets/images/product_tiramisu_torta_1794713191804.jpg'),
        ('Pavlova de estación', 'Merengue crocante y centro aireado con chantilly de vainilla y frutos rojos frescos.', 27900.00, 8, 'Tortas', '/assets/images/product_pavlova_estacion_1794713190956.jpg'),
        ('Pan de masa madre', 'Hogaza de fermentación natural, corteza crujiente y miga aireada.', 6900.00, 22, 'Panadería', '/assets/images/product_sourdough_1794710285604.jpg'),
        ('Brunch Aurum', 'Croissant relleno a elección, café de grano a elección, jugo de naranja y sándwich jamón/queso.', 17900.00, 14, 'Brunch', '/assets/images/product_brunch_aurum_1p_1794714160093.jpg'),
        ('Brunch Americano', 'Pancakes artesanales con miel de maple, huevos revueltos, tostada masa madre con tocino, jugo de naranja y café de grano.', 18900.00, 14, 'Brunch', '/assets/images/product_brunch_americano_1794714161951.jpg')
) AS v(name, description, price, stock, category, image_url)
WHERE NOT EXISTS (
    SELECT 1 FROM products p WHERE LOWER(p.name) = LOWER(v.name)
);
