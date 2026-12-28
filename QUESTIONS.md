## Why page size 65536 is encoded as 1?

The page size defined in the database header area with offset 16 as big endian. It uses 2 byte. According to spec, page
number is a
any number of power of 2 in range [512 - 32768] and special size 65536. That special size does not fit into 16 bites,
because max number for 2 bytes is 65535. That is why, there is a trick with number 1. The number 1 is a number with
power of 2, but it is out of allowed range. If database meet 1 as page size it tractate it as 65536.
