import pymysql

# Fallback compatibility if mysqlclient is unavailable in certain environments
pymysql.install_as_MySQLdb()
