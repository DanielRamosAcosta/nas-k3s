package namespaces.databases.mariadb

// Values sealed with kubeseal: ciphertext, safe to commit.
internal object Secrets {
  val admin =
      mapOf(
          "MYSQL_ROOT_PASSWORD" to
              "AgCci4Vwp+bTJQyesGdSoqaaYOTfIabjvcGedNiRBmDy8lbfVqruSV5WU3IavKioqQHUojCSf6D6vHZtdTaixwyEM4+YYlFkCHIPFAGcEcCrAmeaquC7o72r9mjxsmeWwujZ+QUVSk4RB59INWEejKBplD0L2LFpwzvUtKmJpGgGsDsTh+64BZM9/CNZFmSC5ljK5gF7QTyrMFe3UKI4RvSj6Pi4T+zCtJhsk7Pi9d1nHUf1wASwkGzzb97Xl7cMmRwwmS6ZG95g/DBJ202awe9S+fwVVJnVi0oq32QrzyGnIjaxb0GsjA5A8iE9SaSO+MkmCpcCqlV1SgGLjtlVWngMc1xbZJ9HGBxcEJZm5HTBduo3QLrfFffc7/Zd9DmSIX/c4vIBNcsA7a7d2Msxx9/9T8XRxe1/SWVxMlt3+pH2VWogq6iZz2Vk98Ao78F/rwZdVdGMtyNAdxCPqN2BKEJ8iNqWnZMgGRllQfAndeQAA1px2riFRvg+zycH9vv7UBxvYfGAYdaPzcyAfySRh8KTv+vlNsx6H9QQKqvr5sGTp8TS2p4fqImBXVntAaul6fJUN0yVv5ji+Bp7pdaOtCT/dJE5gtxsyzLFMWdHLqn2Uu2EBZJqOdr2fLvkRMkBHXKcYgsXmuLKgJxr6qDa7iCPKoNgjNT4BbeeghD8nGuclOHKb2ZLS/A4accMzkYkvMTFxwuXqSf6uwokY+xEj4j/ywC2JFEdA8My0zguyAkRv5aI33w=",
      )

  val monitoring =
      mapOf(
          "USER_PASSWORD" to
              "AgCXelI24rBgimH63vRM0RJs/z+vQW/iVj7hg++OWrZn+T4+Kao4g7+1BzjvvMQOK8s6ukqWuINAxd7YZuQCHtlgX7azbYjKOBzDvoQ1cf3Em7oAwWeonHr4RU/bOP2FF9zom5F/55mSY4cu6FfFdW4mf4/s+IQ3L8GUqMTwkFAAXYZu9c2xTchX24Yp+oHGvgb9eNSGGzP/kv8KEvWr4sC98xU4cX9JRhNZnCrjUE97Cxp46+TMQDwbhVHHCMF9BFU/zBdbwlfBf6pP+90LwU9vvULfdusp1iPs2ZdM3E+k3RVQ2LfnmBpXXBf2X7CXylfFwYa+kuRA/hB9QggiraD2I5WS7bCC6YDMF2hmKawP6j4Sl6wreqJwV/dxLzecQDnpK/VdnrRv8W2lnLmvOrN260bJWAF78hx+q7tVbe2K6Fji5qgJG8g6r8Xxt+7nbUVvpWOboswKRdlrBVXNv7t+f3aw8kYAJSQYBVoeWsv17X8FEQ/B0T9nyH2c1Oq97hG4BWfysM+ZZbGvXEzu6MEtWTaf+C6FVLFejI2Eq7x+lbBzcMmc9ZnV5EQIOBI/mYZA3MJQZ97ORIqE70oflyY+7iTaC4fKxGJb97SaqCsl1MsWjSNE+kosFIBiuFWh+Kvk7tl8Gb+vifAjjS+CN2pc4NQsoQp+E6UkJXPKDIjqGWZKXLeW9M+IXk7QDW5BSl7Sd7TpBJ0SXq3kyEaLd6A2gBKJORuHRb2egduKQ6jb3Q==",
      )

  val exporterMyCnf =
      mapOf(
          "my.cnf" to
              "AgCNb3JoPKd9yq8pXztUcLq8MJef9BT4Bc6BJ+F63A7TTtXorun7Y/NXTwXWwYbB6oUKqjVZMVkXsQKcfzqHiXxETYhC17Bxfr7dez83kPLh8k1JcqhIndUYO+//rEXZp/NLD6Pxtc7SqNNQHTkX8V4ffuOhlAj247ov9ba11ECypBEip5hdPNysgCP/HrnJafuj8NeAv8a1b4M1adFifUJr1ew1X1WyUHIwlTfuMuHAjs3brEe1oXVPRR/v//0s3VWDz0rSWcsO2nnSo63u3/JH7ZIXqRYftx1hS+Q1o0b3yV/fv8iirGx1jYOsDfQwK0aCjWqS0O2UfwB1iIcnRypWmf5Lq/lbZqvdUri6yyeeBLFJL+Vr00Ew6qK3+z5ntoXnAEuxFhHBAOz9wcPJjZ/fFw6D5rw9fy6Jz3donASW3X5hCqHbeAhVx2xWUveaATvY+KMlBb4JosV+DPIM8BBhmGLBEB8VPHKiBUhk1ZqWBK1iZimi/fd669L6Lf9g+OXOqbc3iR7dcyOV6DMVbsndIXz+H7dr+RH1tT+8dta6leqbxQU09ruHAzO5bFi+Y6mSeoq4Kl52EMF5+0tmoWOMIl5pSblJLHC+oNbWO53UkrFs11CMTQMvVZQHfp1k1Lkh0WrvX++JCAQjjrxywVfskkPw93rxNqt8G3fazHvXyONOi5hpImn4DLX/2cVmA3umy+C6t8rcl5SyYn2a7YcIw33F/ASab2NSZyEfr7MBLqccuqx2RCyLkiaVzrxgYRCuAJ1TNZMASvvHcijBtlkvATx3Mu++rKzIg94lIHYCqxEhsnsD+cQnB8NY5dVUbOKvzulKS0iqXDjURw==",
      )
}
