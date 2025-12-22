(ns main
  (:gen-class))



(defn create-config
  "Create configuration map with defaults"
  [num-philosophers think-time eat-time num-meals]
  {:num-philosophers num-philosophers
   :think-time think-time
   :eat-time eat-time
   :num-meals num-meals
   :timeout 5000})

(defn print-stats
  [stats forks]

  (println "\n" (apply str (repeat 60 "=")))
  (println "DINING PHILOSOPHERS SIMULATION RESULTS")
  (println (apply str (repeat 60 "=")))

  (println "\nFork Usage Statistics:")
  (println (format "%-6s %-10s" "Fork" "Use Count"))
  (println (apply str (repeat 20 "-")))
  (doseq [fork forks]
    (println (:id @fork) (:use-count @fork)))

  (println "\nPhilosopher Statistics:")
  (println (format "%-6s %-12s %-12s %-15s %-15s"
                   "ID" "Think(ms)" "Eat(ms)" "Meals" "Failed Att."))
  (println (apply str (repeat 70 "-")))

  (let [{:keys [thinking eating successful-meals failed-attempts]} @stats]
    (doseq [i (range (count thinking))]
      (println (format "%-6d %-12d %-12d %-15d %-15d"
                       i
                       (nth thinking i)
                       (nth eating i)
                       (nth successful-meals i)
                       (nth failed-attempts i))))))


(defn create-forks [n]
  (vec (for [i (range n)]
         (ref {:id i, :use-count 0, :used? false}))))


(defn get-fork-ids
  [philosopher-id num-forks]
  [philosopher-id (mod (inc philosopher-id) num-forks)])

(defn pick-up-forks
  [philosopher-id forks]
  (let [[left-id right-id] (get-fork-ids philosopher-id (count forks))
        mini (min left-id right-id)
        maxi (max left-id right-id)
        first-fork (nth forks mini)
        second-fork (nth forks maxi)]
    (dosync
      (loop []
        (when (or (not= (:used? @first-fork))
                  (not= (:used? @second-fork)))
          (Thread/sleep 1)
          (recur)))
      (alter first-fork update :use-count inc)
      (alter second-fork update :use-count inc)
      [first-fork second-fork])))

(defn release-forks
  [forks]
  (dosync
    (doseq [fork forks]
      (alter fork assoc :used? false))))

;; ====================
;; Philosopher Lifecycle
;; ====================

(defn think
  [philosopher-id think-time stats]
  (let [think-duration (rand-int think-time)]
    (Thread/sleep (long think-duration))
    (swap! stats update-in [:thinking philosopher-id] + think-duration)))

(defn eat
  [philosopher-id eat-time stats]
  (let [eat-duration (rand-int eat-time)]
    (Thread/sleep (long eat-duration))
    (swap! stats update-in [:eating philosopher-id] + eat-duration)))

(defn philosopher
  [id forks config stats]
  (let [{:keys [think-time eat-time num-meals timeout]} config]
    (try
      (loop [meals-eaten 0]
        (when (< meals-eaten num-meals)
          (think id think-time stats)
          (let [attempts (atom 0)]
            (try
              (let [acquired-forks (pick-up-forks id forks)]

                (eat id eat-time stats)
                (release-forks acquired-forks)
                (swap! stats update-in [:successful-meals id] inc))
              (catch Exception e
                (swap! stats update-in [:failed-attempts id] inc))))

          (recur (inc meals-eaten))))
      (catch Exception e
        (println "Philosopher" id "terminated:" (.getMessage e))))))


(defn init-stats
  [num-philosophers]
  (atom {:thinking (vec (repeat num-philosophers 0))
         :eating (vec (repeat num-philosophers 0))
         :successful-meals (vec (repeat num-philosophers 0))
         :failed-attempts (vec (repeat num-philosophers 0))}))

(defn run-simulation
  "Run the dining philosophers simulation"
  [config]
  (let [{:keys [num-philosophers]} config
        forks (create-forks (+ num-philosophers 1))
        stats (init-stats num-philosophers)

        philosophers (doall
                       (map (fn [id]
                              (future
                                (philosopher id forks config stats)))
                            (range num-philosophers)))]

    (println (:id @(nth forks 0)))
    (doseq [p philosophers]
      @p)

    (print-stats stats forks)))


(defn -main
  "Main function to run the simulation"
  [& args]
  (let [config (create-config 1 5 5 2)]

    (println "Starting Dining Philosophers Simulation")
    (println "Configuration:" config)
    (println "\nRunning with timeout-based solution...")
    (run-simulation config)))