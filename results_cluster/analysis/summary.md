# Analysis summary

## Runtime, speedup and efficiency

         method    n  workers  threads_per_worker  total_threads  machines  launches  samples  worst_iqr_pct    median_ms  launch_min_ms  launch_max_ms  speedup  efficiency  vs_parallel_same_threads
ikj_distributed 1000        1                   6              6         1         3       15      10.664767   165.696131     165.217768     173.338530 3.301910    0.550318                  1.645756
ikj_distributed 1000        2                   6             12         2         3       15       6.219790   728.645760     717.347232     745.057833 0.750864    0.062572                       NaN
   ikj_parallel 1000        0                   6              6         1         3       15       0.495825   100.680857      88.783359     101.688797 5.434138    0.905690                       NaN
 ikj_sequential 1000        0                   1              1         1         3       15       0.268501   547.113646     526.200669     618.965732 1.000000    1.000000                       NaN
ikj_distributed 2000        1                   6              6         1         3       15       2.510350  1252.466161    1238.342740    1289.066571 4.368107    0.728018                  1.368912
ikj_distributed 2000        2                   6             12         2         3       15      50.090598  3297.500100    3064.839948    3338.298611 1.659107    0.138259                       NaN
   ikj_parallel 2000        0                   6              6         1         3       15       8.300940   914.935495     913.420448     915.291135 5.979553    0.996592                       NaN
 ikj_sequential 2000        0                   1              1         1         3       15       0.035564  5470.905645    5346.439621    5500.701206 1.000000    1.000000                       NaN
ikj_distributed 3000        1                   6              6         1         3       15       2.862727  4159.405050    4149.742850    4219.506724 4.378094    0.729682                  1.278091
ikj_distributed 3000        2                   6             12         2         3       15       1.806616  7964.080648    7542.944398    7968.531932 2.286550    0.190546                       NaN
   ikj_parallel 3000        0                   6              6         1         3       15       6.400497  3254.389575    3206.797923    3344.431251 5.595601    0.932600                       NaN
 ikj_sequential 3000        0                   1              1         1         3       15       0.045723 18210.266461   18195.664874   18227.958322 1.000000    1.000000                       NaN

## Distributed phases

         method    n  workers  threads_per_worker  total_threads  machines  distribute_ms  compute_ms  collect_ms  worker_compute_min_ms  worker_compute_max_ms  end_to_end_ms  communication_share_pct  worker_imbalance
ikj_distributed 1000        1                   6              6         1      30.565815  119.783968   15.636546             119.296646             119.296646     165.696131                27.883790          1.000000
ikj_distributed 1000        2                   6             12         2     499.455191   58.893382  151.288137              53.677208              58.441314     728.645760                89.308600          1.088755
ikj_distributed 2000        1                   6              6         1     109.625348 1074.680208   54.085619            1074.253049            1074.253049    1252.466161                13.071089          1.000000
ikj_distributed 2000        2                   6             12         2    2141.320395  538.003540  610.203218             456.771437             537.657267    3297.500100                83.442715          1.177082
ikj_distributed 3000        1                   6              6         1     306.307514 3727.066629  165.009616            3726.702963            3726.702963    4159.405050                11.331359          1.000000
ikj_distributed 3000        2                   6             12         2    4690.711008 1860.534939 1357.887425            1572.689523            1860.138519    7964.080648                75.948483          1.182775

## Data volume per multiplication

         method    n  workers  threads_per_worker  total_threads  machines  payload_mb  loopback_mb  external_rx_mb  external_tx_mb  measured_mb  distribute_rate_mb_s  measured_over_payload
ikj_distributed 1000        1                   6              6         1        24.0    24.038499        0.000000        0.000000    24.038641            523.460605               1.001610
ikj_distributed 1000        2                   6             12         2        32.0    16.026227        4.450042       12.091601    32.567818             46.888233               1.017744
ikj_distributed 2000        1                   6              6         1        96.0    96.152483        0.000272        0.000174    96.152979            583.806585               1.001594
ikj_distributed 2000        2                   6             12         2       128.0    64.102563       17.804135       48.384005   130.280087             45.292506               1.017813
ikj_distributed 3000        1                   6              6         1       216.0   216.346312        0.001806        0.003094   216.349622            472.767162               1.001619
ikj_distributed 3000        2                   6             12         2       288.0   144.231897       40.085104      108.861254   293.159476             46.152695               1.017915

## Memory

         method    n  workers  threads_per_worker  total_threads  machines        role  est_storage_mb    heap_mb  heap_max_node_mb     rss_mib  peak_rss_mib
ikj_distributed 1000        1                   6              6         1 coordinator            24.0  46.820784         46.820784  838.250000    838.253906
ikj_distributed 1000        1                   6              6         1     workers            24.0  34.216640         34.216640 1700.484375   2179.042969
ikj_distributed 1000        2                   6             12         2 coordinator            24.0  31.126984         31.126984  994.695312    994.695312
ikj_distributed 1000        2                   6             12         2     workers            32.0  54.005448         27.941856 2973.871094   3970.441406
   ikj_parallel 1000        0                   6              6         1  single_jvm            24.0  25.736456         25.736456  219.347656    219.359375
 ikj_sequential 1000        0                   1              1         1  single_jvm            24.0  25.730768         25.730768  212.851562    212.863281
ikj_distributed 2000        1                   6              6         1 coordinator            96.0 103.126736        103.126736 1158.894531   1158.894531
ikj_distributed 2000        1                   6              6         1     workers            96.0 109.752288        109.752288 1702.355469   2179.042969
ikj_distributed 2000        2                   6             12         2 coordinator            96.0 103.136328        103.136328 1254.074219   1254.074219
ikj_distributed 2000        2                   6             12         2     workers           128.0 149.442504         75.774096 3052.128906   3970.441406
   ikj_parallel 2000        0                   6              6         1  single_jvm            96.0  97.736456         97.736456  433.648438    433.648438
 ikj_sequential 2000        0                   1              1         1  single_jvm            96.0  97.730768         97.730768  427.187500    427.191406
ikj_distributed 3000        1                   6              6         1 coordinator           216.0 223.134168        223.134168 2818.214844   2818.214844
ikj_distributed 3000        1                   6              6         1     workers           216.0 225.852792        225.852792 1653.464844   2207.316406
ikj_distributed 3000        2                   6             12         2 coordinator           216.0 223.136800        223.136800 2003.414062   2003.421875
ikj_distributed 3000        2                   6             12         2     workers           288.0 308.398752        154.338008 3208.679688   4139.761719
   ikj_parallel 3000        0                   6              6         1  single_jvm           216.0 217.736456        217.736456  707.738281    707.742188
 ikj_sequential 3000        0                   1              1         1  single_jvm           216.0 217.730768        217.730768  710.960938    710.964844

## Cluster setup

 workers  machines  count  median_s  minimum_s  maximum_s
       1         1      9  0.561669   0.493597   0.640782
       2         2      9  0.579826   0.512111   0.623027

## Correctness

   n  verifications  passed  distinct_ikj_checksums  ikj_checksum  basic_max_relative_difference
1000             12      12                       1  2.249774e+09                            NaN
2000             12      12                       1  1.800248e+10                            NaN
3000             12      12                       1  6.075823e+10                            NaN

## Rows with a status other than OK

(none)
