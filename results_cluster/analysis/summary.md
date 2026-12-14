# Analysis summary

## Runtime, speedup and efficiency

         method    n  workers  threads_per_worker  total_threads  machines  launches  samples  worst_iqr_pct    median_ms  launch_min_ms  launch_max_ms  speedup  efficiency  vs_parallel_same_threads
ikj_distributed 1000        1                   6              6         1         3       15      11.482020   175.992784     174.772155     176.303917 3.069800    0.511633                  1.811034
ikj_distributed 1000        2                   6             12         2         3       15       5.098171   751.531725     678.806297     824.525423 0.718882    0.059907                       NaN
   ikj_parallel 1000        0                   6              6         1         3       15      15.091511    97.178076      92.855694     110.254998 5.559511    0.926585                       NaN
 ikj_sequential 1000        0                   1              1         1         3       15       8.453370   540.262629     524.665207     589.385507 1.000000    1.000000                       NaN
ikj_distributed 2000        1                   6              6         1         3       15       2.422673  1257.373512    1248.541573    1281.528306 4.351823    0.725304                  1.372911
ikj_distributed 2000        2                   6             12         2         3       15       4.179151  3496.388187    3142.347505    3574.878562 1.565006    0.130417                       NaN
   ikj_parallel 2000        0                   6              6         1         3       15       4.831434   915.844720     914.075970     917.890879 5.974667    0.995778                       NaN
 ikj_sequential 2000        0                   1              1         1         3       15       0.058681  5471.867525    5345.805614    5503.760555 1.000000    1.000000                       NaN
ikj_distributed 3000        1                   6              6         1         3       15       3.181667  4168.719693    4120.844910    4302.084767 4.366014    0.727669                  1.277853
ikj_distributed 3000        2                   6             12         2         3       15      11.906770  8106.240062    7948.642693    8218.107163 2.245269    0.187106                       NaN
   ikj_parallel 3000        0                   6              6         1         3       15       3.106768  3262.283357    3223.352342    3283.115661 5.579126    0.929854                       NaN
 ikj_sequential 3000        0                   1              1         1         3       15       0.059223 18200.690349   18199.525771   18770.950380 1.000000    1.000000                       NaN

## Distributed phases

         method    n  workers  threads_per_worker  total_threads  machines  distribute_ms  compute_ms  collect_ms  worker_compute_min_ms  worker_compute_max_ms  end_to_end_ms  communication_share_pct  worker_imbalance
ikj_distributed 1000        1                   6              6         1      30.109408  129.909840   14.553569             129.545606             129.545606     175.992784                25.377732          1.000000
ikj_distributed 1000        2                   6             12         2     501.727933   81.845107  167.064262              75.555456              78.676293     751.531725                88.990547          1.041305
ikj_distributed 2000        1                   6              6         1     110.282953 1092.464552   57.307170            1092.080521            1092.080521    1257.373512                13.328587          1.000000
ikj_distributed 2000        2                   6             12         2    2144.662052  635.247910  718.276368             537.900990             632.358354    3496.388187                81.882739          1.175604
ikj_distributed 3000        1                   6              6         1     297.129669 3703.642210  173.351978            3703.282717            3703.282717    4168.719693                11.285999          1.000000
ikj_distributed 3000        2                   6             12         2    3974.537915 2186.946110 1657.041309            1824.992030            2177.889926    8106.240062                69.472150          1.193370

## Data volume per multiplication

         method    n  workers  threads_per_worker  total_threads  machines  payload_mb  loopback_mb  external_rx_mb  external_tx_mb  measured_mb  distribute_rate_mb_s  measured_over_payload
ikj_distributed 1000        1                   6              6         1        24.0    24.038499        0.000000        0.000000    24.038565            524.669191               1.001607
ikj_distributed 1000        2                   6             12         2        32.0    16.026175        4.455853       12.088829    32.569474             47.834690               1.017796
ikj_distributed 2000        1                   6              6         1        96.0    96.152743        0.000484        0.000272    96.153181            580.508254               1.001596
ikj_distributed 2000        2                   6             12         2       128.0    64.102407       17.824702       48.356863   130.279567             45.243095               1.017809
ikj_distributed 3000        1                   6              6         1       216.0   216.346312        0.001594        0.000931   216.349577            495.069415               1.001618
ikj_distributed 3000        2                   6             12         2       288.0   144.231965       40.109632      108.781945   293.122862             52.358352               1.017788

## Memory

         method    n  workers  threads_per_worker  total_threads  machines        role  est_storage_mb    heap_mb  heap_max_node_mb     rss_mib  peak_rss_mib
ikj_distributed 1000        1                   6              6         1 coordinator            24.0  31.120248         31.120248  835.371094    835.378906
ikj_distributed 1000        1                   6              6         1     workers            24.0  34.027648         34.027648 1778.632812   2170.679688
ikj_distributed 1000        2                   6             12         2 coordinator            24.0  46.831664         46.831664  995.601562    995.605469
ikj_distributed 1000        2                   6             12         2     workers            32.0  53.148872         26.810056 3478.632812   3914.292969
   ikj_parallel 1000        0                   6              6         1  single_jvm            24.0  25.736304         25.736304  219.441406    219.453125
 ikj_sequential 1000        0                   1              1         1  single_jvm            24.0  25.730768         25.730768  212.871094    212.878906
ikj_distributed 2000        1                   6              6         1 coordinator            96.0 109.766944        109.766944 1163.199219   1163.199219
ikj_distributed 2000        1                   6              6         1     workers            96.0 106.047640        106.047640 1772.804688   2170.679688
ikj_distributed 2000        2                   6             12         2 coordinator            96.0 103.138504        103.138504 1236.386719   1236.386719
ikj_distributed 2000        2                   6             12         2     workers           128.0 149.650816         75.199080 3470.625000   3914.292969
   ikj_parallel 2000        0                   6              6         1  single_jvm            96.0  97.736456         97.736456  434.113281    434.113281
 ikj_sequential 2000        0                   1              1         1  single_jvm            96.0  97.730768         97.730768  427.394531    427.394531
ikj_distributed 3000        1                   6              6         1 coordinator           216.0 223.988952        223.988952 2919.742188   2919.742188
ikj_distributed 3000        1                   6              6         1     workers           216.0 226.020088        226.020088 1774.957031   2170.679688
ikj_distributed 3000        2                   6             12         2 coordinator           216.0 223.138160        223.138160 1975.296875   1975.296875
ikj_distributed 3000        2                   6             12         2     workers           288.0 309.577032        155.555224 3483.371094   4172.324219
   ikj_parallel 3000        0                   6              6         1  single_jvm           216.0 217.736456        217.736456  707.773438    707.777344
 ikj_sequential 3000        0                   1              1         1  single_jvm           216.0 217.730768        217.730768  709.218750    709.222656

## Cluster setup

 workers  machines  count  median_s  minimum_s  maximum_s
       1         1      9  0.596911   0.538235   0.675777
       2         2      9  0.563826   0.509581   0.623284

## Correctness

   n  verifications  passed  distinct_ikj_checksums  ikj_checksum  basic_max_relative_difference
1000             12      12                       1  2.249774e+09                            NaN
2000             12      12                       1  1.800248e+10                            NaN
3000             12      12                       1  6.075823e+10                            NaN

## Rows with a status other than OK

(none)
