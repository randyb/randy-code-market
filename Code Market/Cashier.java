import Util;
class Cashier {
    final Point reg; // register location
    Cashier(Point reg) {
        this.reg = reg;
    }

    void run() {
        init();
        while (true) {
            placeTruckOrder();
            robot.getList().clear();
            Order order;
            while ((order = robot.takeOrder()) == null);
            boolean isNight = store.getHour() >= 22 || store.getHour() < 6;
            for (Product p : order.getProducts()) {
                if ((p.isAdultsOnly() && (!robot.getCustomer().isAdult() || (p.isAlcohol() && isNight))) ||
                        !p.isInSeason()) {
                    order.remove(p);
                    continue;
                }
                for (int i=0; i < order.getCount(p); ++i) {
                    robot.getList().add(p);
                }
            }
            if (robot.getList().isEmpty()) {
                continue;
            }
            move(Direction.UP);
            while (robot.getX() != 0) {
                move(Direction.LEFT);
            }
            move(Direction.UP);
            if (store.isTruckHere()) {
                robot.turn(Direction.LEFT);
                for (Product product : order.getProducts()) {
                    if (robot.getDelivery().contains(product)) {
                        robot.pick(product);
                    }
                }
                for (Product product : robot.getDelivery()) { 
                    robot.pick(product);
                    if (robot.getCarried().size() >= (robot.getCapacity() - robot.getList().size() - 3)) {
                        break;
                    }
                }
            }
            move(Direction.RIGHT);
            move(Direction.UP);
            //System.err.println("list: " + robot.getList());
            Map<Product, Integer> orderCounts = robot.getList().stream().collect(Collectors.toMap(p->p, p->1, Integer::sum));
            Map<Product, Integer> carriedCounts = robot.getCarried().stream().collect(Collectors.toMap(p->p, p->1, Integer::sum));
            //System.err.println("orderCounts: " + orderCounts);
            //System.err.println("carriedCounts: " + carriedCounts);
            walkPath(point -> {
                Map<Product, List<Direction>> prodsDirs = productDirMap.getOrDefault(point, Map.of());
                //System.err.println(point);
                //System.err.println(prodsDirs);
                prodsDirs.forEach((product, dirs) -> {
                    for (Direction dir : dirs) {
                        int orderCount = orderCounts.getOrDefault(product, 0);
                        int carriedCount = carriedCounts.getOrDefault(product, 0);
                        Point dxdy = dirdx.get(dir);
                        Point shelf = new Point(point.x + dxdy.x, point.y + dxdy.y);
                        int shelfCount = store.getStock(shelf.x, shelf.y);
                        //System.err.println(Map.of("Product", product, "orderCount", orderCount, "carriedCount", carriedCount, "shelfCount", shelfCount));
                        if (orderCount > carriedCount) {
                            int numToGet = Math.min(orderCount - carriedCount, shelfCount);
                            if (numToGet > 0) {
                                robot.turn(dir);
                                for (int i=0; i < numToGet; ++i) {
                                    if (robot.pick(product)) {
                                        carriedCounts.merge(product, 1, Integer::sum);
                                    }
                                }
                            }
                        } else if (orderCount < carriedCount) {
                            int numToPut = Math.min(carriedCount, productToEntityMap.get(product).max - shelfCount);
                            if (numToPut > 0) {
                                robot.turn(dir);
                                for (int i=0; i < numToPut; ++i) {
                                    if (robot.putOnShelf(product)) {
                                        carriedCounts.merge(product, -1, Integer::sum);
                                    }
                                }
                            }
                        }
                    }
                });
            });

            move(Direction.DOWN);
            Direction bagDir = reg.x+1 < robot.getX() ? Direction.LEFT : Direction.RIGHT;
            if (bagDir == Direction.LEFT) {
                move(Direction.DOWN);    
            }
            while (robot.getX() != reg.x+1) {
                move(bagDir);
            }
            while (robot.getY() != reg.y) {
                move(Direction.DOWN);
            }
            for (Product p : robot.getCarried()) {
                robot.putInBag(p);
            }
            order.removeRemaining();
            robot.move(Direction.LEFT);
            robot.turn(Direction.DOWN);
        }
    }
}
