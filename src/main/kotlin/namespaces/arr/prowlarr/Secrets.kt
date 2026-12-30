package namespaces.arr.prowlarr

import dsl.sealedsecrets.SealedKey

// Values sealed with kubeseal: ciphertext, safe to commit.

internal enum class ProwlarrSecret(override val ciphertext: String) : SealedKey {
  // Sealed cluster-wide: every app that calls the API emits its own copy.
  API_KEY(
      "AgCOUj6c5w46L5Uo3E5QmcJB3mDLFqTRFEJwBpZqRvY47reFfzYFtZxjlRSwWa1kWy+SccRyNRX1qi4uBhXcUYfD2oXSW0XEvZ3c1WSFC0t44ANh+6k762psA4cEUc7JMu8Yu0m4DiB9uiF8EN3Fyl+1rknXPnMEAphexLXBLJmvfpRFBWQyAPyyvlrq+9d/AdOH6ZFlJ69ihnLxElXl/UVBszDFimFuVgwYdqHmDRqPiTxQGTnhTCHeEqJtLceK+VbqkSPHOvNcdISYl7fzI0bmiqrIDkmIkRkKUJTJVADFwFFCoqvGC1B4F+a5NVjLULIlFTNL64okE1ph7cxdraVP1qqQnSVQwW1uP85jgtbHx5eysP+RsKN262C3toSYmJrotlXXH0GZQCiV/qv9EiB5W9igPTS81zcvkPbYgWHir+7SQXiuzdnkQ1z4jebksKxPwOxfZ6+sgmYPVx9XL6+XJmxFJXVJefQMPNDp/mgwqzn3+yvsm9SA1+FNv1AwqvUe7f2sSBVg/NECnlNjSu8M3kc6i82NMH8pKbW85dN6kjGNHoZdOzzXR90WdVT8ji3aq9ly47EKyeToD49f4rJ18xjA9fFB5+EOOLCBPM6WBK7iJk6N9UShtD5IkM7LamJu1Wh8jbunH/u5DqCd/dfMr5OtBUibW5lsjgT+zV/YSsr+n8n+gdOonsu8Rb5EkhL1i4BYUM+bdvHLoFlH2B8Fzenx+20kEqg6NEfDAocTaQ=="
  ),
}
