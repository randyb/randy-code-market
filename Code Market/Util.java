record Point(int x, int y){String toString(){return x + "," + y;}}
record ProdCount(Entity entity, int max){}
Map<Product, ProdCount> productToEntityMap = Map.of(
    Product.COGNAC, new ProdCount(Entity.COGNAC_CABINET, 9),
    Product.HONEY, new ProdCount(Entity.HONEY_STALL, 6),
    Product.WHISKY, new ProdCount(Entity.WHISKY_CABINET, 9),
    Product.WATERMELON, new ProdCount(Entity.WATERMELON_TABLE, 4+5),
    Product.MILK, new ProdCount(Entity.MILK_STAND, 8),
    Product.JAM, new ProdCount(Entity.JAM_TABLE, 4),
    Product.CIGARETTES, new ProdCount(Entity.CIGARETTE_STAND, 9),
    Product.FERTILIZER, new ProdCount(Entity.FERTILIZER_TABLE, 4),
    Product.BEER, new ProdCount(Entity.BEER_FRIDGE, 12),
    Product.TANGERINE, new ProdCount(Entity.TANGERINE_TABLE, 9+5),
    Product.SODA, new ProdCount(Entity.FRIDGE, 25),
    Product.EASTERCAKE, new ProdCount(Entity.EASTER_TABLE, 8),
    Product.PUMPKIN, new ProdCount(Entity.PUMPKIN_TABLE, 4+5),
    Product.STRAWBERRY, new ProdCount(Entity.STRAWBERRY_STAND, 8),
    Product.TOMATO, new ProdCount(Entity.TOMATO_TABLE, 4+5),
    Product.CAVIAR, new ProdCount(Entity.CAVIAR_FRIDGE, 3),
    Product.MASK, new ProdCount(Entity.MASK_STAND, 8),
    Product.FIREWORKS, new ProdCount(Entity.FIREWORKS_STAND, 8),
    Product.TREE, new ProdCount(Entity.TREE_STAND, 2),
    Product.STEAK, new ProdCount(Entity.MEAT_FRIDGE, 3),
    Product.BREAD, new ProdCount(Entity.BREAD_SHELF, 8),
    Product.LOBSTER, new ProdCount(Entity.LOBSTER_FRIDGE, 3),
    Product.WINE, new ProdCount(Entity.WINE_STAND, 24),
    Product.TRUFFLE, new ProdCount(Entity.TRUFFLE_FRIDGE, 3),
    Product.TULIPS, new ProdCount(Entity.TULIP_COUNTER, 8),
    Product.ICECREAM, new ProdCount(Entity.ICE_CREAM_COUNTER, 5)); 
Set<Entity> twoTileEntities = Set.of(Entity.TREE_STAND, Entity.BREAD_SHELF, Entity.WINE_STAND,
    Entity.MEAT_FRIDGE, Entity.LOBSTER_FRIDGE, Entity.TRUFFLE_FRIDGE, Entity.TULIP_COUNTER,Entity.ICE_CREAM_COUNTER);
Map<Direction, Point> dirdx = Map.of(
    Direction.UP, new Point(0, 1),
    Direction.DOWN, new Point(0, -1),
    Direction.LEFT, new Point(-1, 0),
    Direction.RIGHT, new Point(1, 0));    
Map<Product, List<Point>> productToPointsMap = new LinkedHashMap<>();
Map<Point, Map<Product, List<Direction>>> productDirMap = new LinkedHashMap<>();
Point pathStart = new Point(1, 5);
Point pathEnd = new Point(4, 5);
List<Point> path = new ArrayList<>();

<T> List<T> newList(T t) {
    List<T> list = new ArrayList<T>();
    list.add(t);
    return list;
}

void init() {
    // build map from points to the products
    productToEntityMap.forEach((p, e) -> {
        List<Cell> cells = store.findAll(e.entity);
        Set<Cell> seen = new HashSet<>();
        for (Cell c : cells) {
            boolean dup = false;
            for (Cell c2 : seen) {
                if (c.getX() == c2.getX() && Math.abs(c.getY() - c2.getY()) == 1) {
                    dup = true;
                    break;
                } else if (c.getY() == c2.getY() && Math.abs(c.getX() - c2.getX()) == 1) {
                    dup = true;
                    break;
                }
            }
            if (dup && twoTileEntities.contains(e.entity)) {
                continue;
            }
            seen.add(c);
            Point point = new Point(c.getX(), c.getY());
            productToPointsMap.merge(p, newList(point), (a, b) -> {a.addAll(b); return a;});
        }
    });
    int x = pathStart.x;
    int y = pathStart.y;
    while (y < pathStart.y + 9) {
        path.add(new Point(x, y++));
    }
    while (x < pathEnd.x) {
        path.add(new Point(x++, y));
    }
    while (y >= pathEnd.y) {
        path.add(new Point(x, y--));
    }
    for (Point p : path) {
        for (Product product : Product.values()) {
            List<Point> shelves = productToPointsMap.get(product);
            List<Direction> dirs = store.getPickupDirections(p.x, p.y, product);
            for (Direction dir : dirs) {
                Point dxdy = dirdx.get(dir);
                Point shelf = new Point(p.x + dxdy.x, p.y + dxdy.y);
                if (shelves.contains(shelf)) {
                    productDirMap.computeIfAbsent(p, _->new HashMap<>())
                        .merge(product, newList(dir), (a, b) -> {a.addAll(b); return a;});
                }
            }
        }
    }
}

void walkPath(Consumer<Point> action) {
    Direction dir = Direction.UP;
    while (true) {
        Point p = new Point(robot.getX(), robot.getY());
        action.accept(p);
        if (p.equals(pathEnd)) {
            return;
        } else if (dir == Direction.UP && p.y == pathStart.y + 9) {
            dir = Direction.RIGHT;
        } else if (dir == Direction.RIGHT && p.x == pathEnd.x) {
            dir = Direction.DOWN;
        }
        move(dir);
    }
}

void move(Direction dir) {
    while (!robot.canMove(dir));
    while (!robot.move(dir));
}

Map<Product, Integer> getStock() {
    Map<Product, Integer> stock = new HashMap<Product, Integer>();
    for (Product product : Product.values()) {
        for (Point p : productToPointsMap.getOrDefault(product, Collections.emptyList())) {
            stock.merge(product, store.getStock(p.x, p.y), Integer::sum);
        }
    }
    return stock;
}

void placeTruckOrder() {
   if (store.isTruckAway()) {
        robot.getList().clear();
        getStock().forEach((product, count) -> {
            if (!product.isInSeason()) return;
            int max = productToEntityMap.get(product).max * productToPointsMap.get(product).size();
            for (int i=0; i < (max - count); ++i) {
                if (robot.getList().size() < store.getTruckCapacity()) {
                    robot.getList().add(product);
                } else {
                    return;
                }
            }
        });
        if (robot.getList().isEmpty()) {
            return;
        }
        store.callDelivery(robot.getList());
   }
}


//init();
//System.err.println(productDirMap);