### API

#### 前端和webserver进行websocket连接，获取上下线消息
```
url:ws://localhost:9092/ws
接收到消息的格式：{"ip":"127.0.0.1","name":"xxxx","type":"CLIENT_ONLINE(上线)/OFF_LINE（下线）"}

```
#### 获得当前所有的线上的客户端
```
url: http://localhost:10641/clients
method: GET
response:
            [
                {
                    "ip":"192.168.3.5",
                    "name":"5OKYIGNR",
                    "online":true,
                    "simulatedCpus":32,
                    "simulatedDiskModel":
                    "Toshiba X300 4TB HDD",
                    "simulatedDiskSize":1000,
                    "simulatedTotalMemory":16384
                }
            ]
```

#### 获得某个线上客户端的状态

```
url: http://localhost:10641/client?name={name}&{starttime}=0&end={endtime}
method: GET
param:
        name: 第一个 api 中获得的 name 字段
        starttime: 起始时间戳（毫秒单位）
        endtime: 结束时间戳(毫秒单位)
response:
            [
                {"avgload":0.0,"cpuUsage":"38.27%","cpunum":16,"diskStorage":"\\\\.\\PHYSICALDRIVE0 型号: UMIS RPEYJ1T24MKN2QWY (标准磁盘驱动器) 大小: 953 GB\nC:\\ 总: 200 GB, 剩余: 30 GB\nD:\\ 总: 751 GB, 剩余: 291 GB\nZ:\\ 总: 15 GB, 剩余: 15 GB\n","id":377,"memory":"总物理内存: 15554 MB, 已用: 14310 MB, 可用: 1244 MB","memoryUsage":"92%","name":"2Y8GNT97","os":"amd64Windows 1110.0","timestamp":1766684933334},
                {"avgload":0.0,"cpuUsage":"40.81%","cpunum":16,"diskStorage":"\\\\.\\PHYSICALDRIVE0 型号: UMIS RPEYJ1T24MKN2QWY (标准磁盘驱动器) 大小: 953 GB\nC:\\ 总: 200 GB, 剩余: 30 GB\nD:\\ 总: 751 GB, 剩余: 291 GB\nZ:\\ 总: 15 GB, 剩余: 15 GB\n","id":374,"memory":"总物理内存: 15554 MB, 已用: 14332 MB, 可用: 1222 MB","memoryUsage":"92.14%","name":"2Y8GNT97","os":"amd64Windows 1110.0","timestamp":1766684930327},{"avgload":0.0,"cpuUsage":"40.06%","cpunum":16,"diskStorage":"\\\\.\\PHYSICALDRIVE0 型号: UMIS RPEYJ1T24MKN2QWY (标准磁盘驱动器) 大小: 953 GB\nC:\\ 总: 200 GB, 剩余: 30 GB\nD:\\ 总: 751 GB, 剩余: 291 GB\nZ:\\ 总: 15 GB, 剩余: 15 GB\n","id":371,"memory":"总物理内存: 15554 MB, 已用: 14300 MB, 可用: 1254 MB","memoryUsage":"91.94%","name":"2Y8GNT97","os":"amd64Windows 1110.0","timestamp":1766684927311},
            ]
```

#### 获取掉线的客户端

```
url: http://localhost:10641/alert
method: GET
response:
            [
                {
                    "ip": "192.168.8.74",
                    "name": "0WHH33JV",
                    "online": false
                }
            ]
```

#### 删除客户端（这个貌似也能用，但是好像没用了）

```
url: http://localhost:10641/delclient?name={name}
method: GET
param:
        name: 第一个 api 中获得的 name 字段
response: {}
```

#### 指定客户端开机/关机

```
url: http://localhost:10641/control
method: POST
param:
        ip: 要操作的机器的ip
        action: string,on或者off
response: {}
```


#### 给客户机修改名称（现在也只能需修改名称）

```
url: http://localhost:10641/rename
method: POST
param:
        ip: 要操作的机器的ip
        name: 要修改的名字
response: {类似{"newName":"111111","success":true,"clientIp":"192.168.3.2",
                "oldName":"A1PHT9PE","message":"客户端名称已从 A1PHT9PE 修改为 111111"}}
```