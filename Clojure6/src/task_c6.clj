(ns task-c6)

;;;an empty route map
;;;it is enough to use either forward or backward part (they correspond to each other including shared reference to number of tickets)
;;;:forward is a map with route start point names as keys and nested map as values
;;;each nested map has route end point names as keys and route descriptor as values
;;;each route descriptor is a map (structure in fact) of the fixed structure where 
;;;:price contains ticket price
;;;and :tickets contains reference to tickets number
;;;:backward has the same structure but start and end points are reverted 
(def empty-map
  {:forward {},
   :backward {}})

(defn route
  "Add a new route (route) to the given route map
   route-map - route map to modify
   from - name (string) of the start point of the route
   to - name (string) of the end poiunt of the route
   price - ticket price
   tickets-num - number of tickets available"
  [route-map from to price tickets-num]
  (let [tickets (ref tickets-num :validator (fn [state] (>= state 0))),     ;reference for the number of tickets 
        orig-source-desc (or (get-in route-map [:forward from]) {}),
        orig-reverse-dest-desc (or (get-in route-map [:backward to]) {}),
        route-desc {:price price,                                            ;route descriptor
                   :tickets tickets},
        source-desc (assoc orig-source-desc to route-desc),
        reverse-dest-desc (assoc orig-reverse-dest-desc from route-desc)]
    (-> route-map
      (assoc-in [:forward from] source-desc)
      (assoc-in [:backward to] reverse-dest-desc))))


(defn book-tickets
  "Tries to book tickets and decrement appropriate references in route-map atomically
   returns map with either :price (for the whole route) and :path (a list of destination names) keys 
          or with :error key that indicates that booking is impossible due to lack of tickets"
  [route-map from to]
  (if (= from to)
    {:path '(), :price 0}


    (let [init-distances {from 0}
          init-previous {from nil}
          init-priority-queue (sorted-map-by
                                (fn [k1 k2]
                                  (compare [(get init-distances k1 Double/POSITIVE_INFINITY) k1]
                                           [(get init-distances k2 Double/POSITIVE_INFINITY) k2])))
          init-priority-queue (assoc init-priority-queue from 0)
          init-visited #{}

          ;; Получить соседей города с доступными билетами
          get-available-neighbors (fn [city]
                                    (let [neighbors (get-in route-map [:forward city])]
                                      (when neighbors
                                        (filter (fn [[_ {:keys [tickets]}]]
                                                  (pos? @tickets))  ;; Только с доступными билетами
                                                neighbors))))

          ;; Основная функция обработки вершины
          process-vertex (fn [{:keys [distances previous queue visited] :as state} current]
                           (println "city == " current)
                           (let [current-dist (get distances current)
                                 neighbors (get-available-neighbors current)]
                             (if (or (empty? neighbors) (= current to))
                               (-> state
                                   (update :queue dissoc current)
                                   (update :visited conj current))

                               ;; Обработка всех соседей
                               (loop [neighbor-entries (seq neighbors)
                                      new-distances distances
                                      new-previous previous
                                      new-queue queue]
                                 (if (empty? neighbor-entries)
                                   {:distances new-distances
                                    :previous new-previous
                                    :queue (dissoc new-queue current)
                                    :visited (conj visited current)}

                                   (let [[neighbor-city {:keys [price]}] (first neighbor-entries)
                                         alt (+ current-dist price)
                                         current-neighbor-dist (get new-distances neighbor-city Double/POSITIVE_INFINITY)]

                                     (if (< alt current-neighbor-dist)
                                       (recur (rest neighbor-entries)
                                              (assoc new-distances neighbor-city alt)
                                              (assoc new-previous neighbor-city current)
                                              (assoc new-queue neighbor-city alt))
                                       (recur (rest neighbor-entries)
                                              new-distances
                                              new-previous
                                              new-queue))))))))

          get_smallest (fn [queue]
            (when (seq queue)
              (reduce (fn [smallest [city dist]]
                        (if (or (nil? smallest)
                                (< dist (second smallest)))
                          [city dist]
                          smallest))
                      nil
                      queue)))

          ]

      ;; Основной цикл алгоритма
      (loop [state {:distances init-distances
                    :previous init-previous
                    :queue init-priority-queue
                    :visited init-visited}]

        (let [{:keys [queue visited]} state
              [current _] (get_smallest queue)]

          (cond
            (or (nil? current) (visited current))
            (let [{:keys [distances previous]} state
                  total-price (get distances to Double/POSITIVE_INFINITY)]
              (if (= total-price Double/POSITIVE_INFINITY)
                {:error false}
                {:error false
                 :price total-price
                 :path (loop [path ()
                              node to]
                         (if (nil? node)
                           (vec path)
                           (recur (conj path node) (get previous node))))}))

            ;; Обрабатываем текущую вершину
            :else
            (recur (process-vertex state current))))))))
  

(def spec1 (-> empty-map
             (route "City1" "Capital"    200 5)
             (route "Capital" "City1"    250 5)
             (route "City2" "Capital"    200 5)
             (route "Capital" "City2"    250 5)
             (route "City3" "Capital"    300 3)
             (route "Capital" "City3"    400 3)
             (route "City1" "Town1_X"    50 2)
             (route "Town1_X" "City1"    150 2)
             (route "Town1_X" "TownX_2"  50 2)
             (route "TownX_2" "Town1_X"  150 2)
             (route "Town1_X" "TownX_2"  50 2)
             (route "TownX_2" "City2"    50 3)
             (route "City2" "TownX_2"    150 3)
             (route "City2" "Town2_3"    50 2)
             (route "Town2_3" "City2"    150 2)
             (route "Town2_3" "City3"    50 3)
             (route "City3" "Town2_3"    150 2)))

(defn booking-future [route-map from to init-delay loop-delay]
  (future 
    (Thread/sleep init-delay) 
    (loop [bookings []]
      (Thread/sleep loop-delay)
      (let [booking (book-tickets route-map from to)]
        (if (not (booking :error))
          bookings
          (recur (conj bookings booking)))))))

(defn print-bookings [name ft]
  (println (str name ":") (count ft) "bookings")
  (doseq [booking ft]
    (println "price:" (booking :price) "path:" (booking :path) )))

(defn run []
  (let [f1 (booking-future spec1 "City1" "City3" 0 1),
        f2 (booking-future spec1 "City1" "City2" 100 1),
        f3 (booking-future spec1 "City2" "City3" 100 1)
        ]
    (print-bookings "City1->City3:" @f1)
    (print-bookings "City1->City2:" @f2)
    (print-bookings "City2->City3:" @f3)
    ))

(run)