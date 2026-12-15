# Analysis summary

## Runtime, speedup and efficiency

         method    n  workers  threads_per_worker  total_threads  machines  launches  samples  worst_iqr_pct    median_ms  launch_min_ms  launch_max_ms  speedup  efficiency  vs_parallel_same_threads
ikj_distributed 1000        1                   6              6         1         3       15      21.255160  1241.151988    1030.285722    2475.866637 0.434459    0.072410                 11.567626
ikj_distributed 1000        2                   6             12         2         3       15      44.836245  1630.297580    1120.118695    1746.007525 0.330755    0.027563                       NaN
ikj_distributed 1000        3                   6             18         3         3       15      12.139292   913.469555     839.139201    1360.672033 0.590309    0.032795                       NaN
   ikj_parallel 1000        0                   6              6         1         3       15      17.030054   107.295312      99.339793     121.457678 5.025655    0.837609                       NaN
 ikj_sequential 1000        0                   1              1         1         3       15       0.931859   539.229234     525.446334     604.379569 1.000000    1.000000                       NaN
ikj_distributed 2000        1                   6              6         1         3       15      24.904326  5119.375885    4679.243663    6763.929704 1.047897    0.174649                  5.542186
ikj_distributed 2000        2                   6             12         2         3       15       7.055821  4936.539831    4789.150413    6294.846080 1.086708    0.090559                       NaN
ikj_distributed 2000        3                   6             18         3         3       15      21.464151  4094.838019    3541.764123    4784.004920 1.310083    0.072782                       NaN
   ikj_parallel 2000        0                   6              6         1         3       15       2.148951   923.710595     912.087417     929.911341 5.807638    0.967940                       NaN
 ikj_sequential 2000        0                   1              1         1         3       15       0.710593  5364.577148    5349.459282    5475.683846 1.000000    1.000000                       NaN
ikj_distributed 3000        1                   6              6         1         3       15      51.016496 13104.958337   13059.646055   13487.855489 1.390693    0.231782                  4.224600
ikj_distributed 3000        2                   6             12         2         3       15       3.434512 11655.017293   10780.945139   14451.820677 1.563701    0.130308                       NaN
ikj_distributed 3000        3                   6             18         3         3       15       8.908541  9185.233522    8673.376138   10955.772509 1.984159    0.110231                       NaN
   ikj_parallel 3000        0                   6              6         1         3       15       1.808853  3102.059154    3100.313277    3113.673846 5.875119    0.979187                       NaN
 ikj_sequential 3000        0                   1              1         1         3       15       0.051742 18224.967964   18218.158714   18762.061399 1.000000    1.000000                       NaN

## Distributed phases

         method    n  workers  threads_per_worker  total_threads  machines  distribute_ms  compute_ms  collect_ms  worker_compute_min_ms  worker_compute_max_ms  end_to_end_ms  communication_share_pct  worker_imbalance
ikj_distributed 1000        1                   6              6         1     527.486594  138.776634  517.314721             135.021799             135.021799    1241.151988                84.179965          1.000000
ikj_distributed 1000        2                   6             12         2     859.062251   74.604934  455.014728              35.823439              69.396200    1630.297580                80.603504          1.937173
ikj_distributed 1000        3                   6             18         3     656.055250   53.187473  201.653002              24.020843              48.718000     913.469555                93.895658          2.028155
ikj_distributed 2000        1                   6              6         1    2083.516317 1289.019295 1417.015479            1259.332300            1259.332300    5119.375885                68.378097          1.000000
ikj_distributed 2000        2                   6             12         2    3025.674473  658.737313 1186.115355             350.725202             655.658200    4936.539831                85.318664          1.869436
ikj_distributed 2000        3                   6             18         3    2771.531158  431.149523  719.888765             236.124842             426.313501    4094.838019                85.263932          1.805458
ikj_distributed 3000        1                   6              6         1    4842.432497 4502.370493 3353.670012            4498.461700            4498.461700   13104.958337                62.541996          1.000000
ikj_distributed 3000        2                   6             12         2    6724.441904 2189.320783 2638.405313            1209.588630            2183.445600   11655.017293                80.333190          1.805114
ikj_distributed 3000        3                   6             18         3    5969.066298 1493.153496 1770.128362             809.846540            1488.393600    9185.233522                84.256918          1.837871

## Data volume per multiplication

         method    n  workers  threads_per_worker  total_threads  machines  payload_mb  loopback_mb  external_rx_mb  external_tx_mb  measured_mb  distribute_rate_mb_s  measured_over_payload
ikj_distributed 1000        1                   6              6         1        24.0     0.000000        8.408532       16.069310    24.479367             28.552868               1.019974
ikj_distributed 1000        2                   6             12         2        32.0     0.000000        8.667160       24.145806    32.810989             29.613473               1.025343
ikj_distributed 1000        3                   6             18         3        40.0    13.349755        5.842054       21.439672    40.633713             47.974440               1.015843
ikj_distributed 2000        1                   6              6         1        96.0     0.000197       33.632108       64.230514    97.862252             29.885302               1.019398
ikj_distributed 2000        2                   6             12         2       128.0     0.000297       34.673913       96.568244   131.246089             31.111331               1.025360
ikj_distributed 2000        3                   6             18         3       160.0    53.397455       23.379123       85.786638   162.552400             46.890695               1.015953
ikj_distributed 3000        1                   6              6         1       216.0     0.002909       75.672083      144.540179   220.210320             29.737121               1.019492
ikj_distributed 3000        2                   6             12         2       288.0     0.002917       78.005965      217.306124   295.321079             31.792510               1.025420
ikj_distributed 3000        3                   6             18         3       360.0   120.193927       52.595329      192.979114   365.786978             48.248752               1.016075

## Memory

         method    n  workers  threads_per_worker  total_threads  machines        role  est_storage_mb    heap_mb  heap_max_node_mb     rss_mib  peak_rss_mib  threads  peak_threads
ikj_distributed 1000        1                   6              6         1 coordinator            24.0  47.109304         47.109304  838.152344    838.156250     36.0          36.0
ikj_distributed 1000        1                   6              6         1     workers            24.0  35.611920         35.611920         NaN           NaN     80.0          85.0
ikj_distributed 1000        2                   6             12         2 coordinator            24.0  47.118056         47.118056  988.226562    988.226562     37.0          37.0
ikj_distributed 1000        2                   6             12         2     workers            32.0  53.409808         27.304920         NaN           NaN    167.0         175.0
ikj_distributed 1000        3                   6             18         3 coordinator            24.0  41.622128         41.622128  997.921875    997.921875     38.0          38.0
ikj_distributed 1000        3                   6             18         3     workers            40.0  73.517760         25.170480         NaN           NaN    245.0         256.0
   ikj_parallel 1000        0                   6              6         1  single_jvm            24.0  25.778936         25.778936  218.046875    218.066406     12.0          14.0
 ikj_sequential 1000        0                   1              1         1  single_jvm            24.0  25.773448         25.773448  221.636719    221.648438      6.0          14.0
ikj_distributed 2000        1                   6              6         1 coordinator            96.0 103.418328        103.418328 1222.960938   1222.960938     37.0          37.0
ikj_distributed 2000        1                   6              6         1     workers            96.0 107.365352        107.365352         NaN           NaN     80.0          85.0
ikj_distributed 2000        2                   6             12         2 coordinator            96.0 103.420200        103.420200 1273.117188   1273.117188     38.0          38.0
ikj_distributed 2000        2                   6             12         2     workers           128.0 149.973184         75.788200         NaN           NaN    166.0         175.0
ikj_distributed 2000        3                   6             18         3 coordinator            96.0 104.811752        104.811752 1263.304688   1263.308594     38.0          38.0
ikj_distributed 2000        3                   6             18         3     workers           160.0 193.032808         64.826304         NaN           NaN    242.0         256.0
   ikj_parallel 2000        0                   6              6         1  single_jvm            96.0  97.779088         97.779088  434.433594    434.460938     12.0          14.0
 ikj_sequential 2000        0                   1              1         1  single_jvm            96.0  97.773448         97.773448  455.652344    455.656250      6.0          14.0
ikj_distributed 3000        1                   6              6         1 coordinator           216.0 223.419504        223.419504 2835.039062   2835.042969     38.0          38.0
ikj_distributed 3000        1                   6              6         1     workers           216.0 227.194496        227.194496         NaN           NaN     85.0          85.0
ikj_distributed 3000        2                   6             12         2 coordinator           216.0 223.617824        223.617824 2229.382812   2229.382812     39.0          39.0
ikj_distributed 3000        2                   6             12         2     workers           288.0 310.930168        155.870880         NaN           NaN    168.0         177.0
ikj_distributed 3000        3                   6             18         3 coordinator           216.0 223.426376        223.426376 2861.292969   2861.292969     37.0          37.0
ikj_distributed 3000        3                   6             18         3     workers           360.0 393.608264        131.996800         NaN           NaN    247.0         264.0
   ikj_parallel 3000        0                   6              6         1  single_jvm           216.0 217.779088        217.779088  732.648438    732.656250     12.0          14.0
 ikj_sequential 3000        0                   1              1         1  single_jvm           216.0 217.773448        217.773448  709.816406    709.820312      6.0          14.0

## Cluster setup

 workers  machines  count  median_s  minimum_s  maximum_s
       1         1      9  0.610004   0.529955   0.689106
       2         2      9  0.610026   0.562278   0.720171
       3         3      9  0.598225   0.533972   0.960219

## Correctness

   n  verifications  passed  distinct_ikj_checksums  ikj_checksum  basic_max_relative_difference
1000             15      15                       1  2.249774e+09                            NaN
2000             15      15                       1  1.800248e+10                            NaN
3000             15      15                       1  6.075823e+10                            NaN

## Rows with a status other than OK

(none)
